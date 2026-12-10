package chat.common.http

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.ContentTransformationException
import io.ktor.server.plugins.NotFoundException
import io.ktor.server.request.path
import io.ktor.server.request.receive
import io.ktor.server.resources.Resources
import io.ktor.server.resources.handle
import io.ktor.server.resources.resource
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.method
import io.ktor.server.routing.options
import io.ktor.util.reflect.TypeInfo
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.serializer
import kotlin.reflect.KType
import kotlin.reflect.full.allSupertypes
import kotlin.reflect.jvm.jvmErasure

private val logger = KotlinLogging.logger {}

/**
 * HTTP 路由统一注册器（严格参考 SimpleKtActor HttpHandlerRegistry 封装）：
 * - 基于 @HttpEndpoint + IResourceHandler<Path, Req, Rep> 自动推导路径与序列化器
 * - 自动注册 OPTIONS 预检并附加 CORS 与 Cache-Control: no-store 响应头
 * - 统一记录请求耗时、参数与响应/异常日志
 */
object HttpHandlerRegistry {
    val httpJson: Json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private data class Binding(
        val method: HttpVerb,
        val path: String,
        val resource: KSerializer<Any>,
        val request: KType,
        val response: KType,
        val requestSerializer: KSerializer<Any?>?,
        val responseSerializer: KSerializer<Any?>?,
        val controller: IResourceHandler<Any, Any, Any>,
    )

    @Suppress("UNCHECKED_CAST")
    fun install(root: Route, controllers: List<IResourceHandler<*, *, *>>) {
        // 1. 反射解析每个 Controller 的 @HttpEndpoint 注解、泛型契约与路径/请求/响应序列化器
        val resources = root.plugin(Resources).resourcesFormat
        val routeBindingList = controllers.map { controller ->
            val endpoint = requireNotNull(controller.javaClass.getAnnotation(HttpEndpoint::class.java)) {
                "Controller 缺少 @HttpEndpoint：${controller.javaClass.name}"
            }
            val contract = controller::class.allSupertypes.single { it.classifier == IResourceHandler::class }
            val (pathType, requestType, responseType) = contract.arguments.map { requireNotNull(it.type) }
            val resourceSerializer = serializer(pathType) as KSerializer<Any>
            require(endpoint.method != HttpVerb.GET || requestType.classifier == Unit::class) {
                "GET Controller 不能声明请求体：${controller.javaClass.name}"
            }
            val requestSerializer = if (requestType.classifier == Unit::class) {
                null
            } else {
                runCatching { serializer(requestType) }.getOrNull()
            }
            val responseSerializer = if (responseType.classifier == Unit::class) {
                null
            } else {
                runCatching { serializer(responseType) }.getOrNull()
            }
            Binding(
                method = endpoint.method,
                path = resources.encodeToPathPattern(resourceSerializer),
                resource = resourceSerializer,
                request = requestType,
                response = responseType,
                requestSerializer = requestSerializer,
                responseSerializer = responseSerializer,
                controller = controller as IResourceHandler<Any, Any, Any>,
            )
        }

        // 2. 校验全部路由的 (HTTP方法, 路径) 组合唯一，防止重复注册
        val uniqueRouteKeySet = mutableSetOf<Pair<HttpVerb, String>>()
        for (binding in routeBindingList) {
            require(uniqueRouteKeySet.add(binding.method to binding.path)) {
                "HTTP 路由重复：${binding.method} ${binding.path}"
            }
        }

        // 3. 按路径分组注册 OPTIONS 预检路由，并逐条挂载业务处理链路
        for ((path, pathBindingList) in routeBindingList.groupBy { it.path }) {
            val allowedMethodHeader = (pathBindingList.map { it.method.name } + "OPTIONS").joinToString(", ")
            root.options(path) {
                addCorsHeaders(call, allowedMethodHeader)
                call.respond(HttpStatusCode.NoContent)
            }
            // 4. 为每条业务路由附加 CORS/禁缓存头、请求体反序列化、耗时日志与统一异常处理
            for (binding in pathBindingList) {
                root.resource(binding.resource) {
                    method(HttpMethod.parse(binding.method.name)) {
                        handle(binding.resource) { resource ->
                            addCorsHeaders(call, allowedMethodHeader)
                            call.response.header(HttpHeaders.CacheControl, "no-store")
                            val startNanos = System.nanoTime()
                            val requestPath = call.request.path()
                            var requestBody: Any = Unit
                            try {
                                requestBody = if (binding.request.classifier == Unit::class) {
                                    Unit
                                } else {
                                    call.receive<Any>(TypeInfo(binding.request.jvmErasure, binding.request))
                                }
                                val responseBody = binding.controller.handlerCall(this@handle, resource, requestBody)
                                val costMillis = (System.nanoTime() - startNanos) / 1_000_000L
                                val statusCode = call.response.status()?.value ?: HttpStatusCode.OK.value
                                logger.info {
                                    "HTTP ${binding.method.name} $requestPath -> $statusCode (${costMillis}ms) " +
                                        "params=${formatRequestParams(call, binding, resource, requestBody)} " +
                                        "resp=${formatResponseBody(binding, responseBody)}"
                                }
                                call.respond(responseBody, TypeInfo(binding.response.jvmErasure, binding.response))
                            } catch (cancellationException: CancellationException) {
                                throw cancellationException
                            } catch (exception: Throwable) {
                                val costMillis = (System.nanoTime() - startNanos) / 1_000_000L
                                val errorStatusCode = resolveErrorStatusCode(call, exception)
                                logger.warn(exception) {
                                    "HTTP ERROR ${binding.method.name} $requestPath -> $errorStatusCode (${costMillis}ms) " +
                                        "params=${formatRequestParams(call, binding, resource, requestBody)}"
                                }
                                throw exception
                            }
                        }
                    }
                }
            }
        }
    }

    private fun formatRequestParams(
        call: ApplicationCall,
        binding: Binding,
        resource: Any,
        requestBody: Any,
    ): String {
        // 1. 分别提取 Query、Path 与请求体对应的 JSON 结构
        val queryJsonObject = buildQueryJsonObject(call)
        val pathJsonObject = buildPathJsonObject(binding, resource, queryJsonObject.keys)
        val bodyJsonElement = buildRequestBodyElement(binding, requestBody)
        // 2. 仅保留非空参数分段并序列化为日志 JSON 字符串
        val sectionName2JsonMap = linkedMapOf<String, JsonElement>()
        if (pathJsonObject.isNotEmpty()) {
            sectionName2JsonMap["path"] = pathJsonObject
        }
        if (queryJsonObject.isNotEmpty()) {
            sectionName2JsonMap["query"] = queryJsonObject
        }
        if (bodyJsonElement != null) {
            sectionName2JsonMap["body"] = bodyJsonElement
        }
        return httpJson.encodeToString(JsonObject.serializer(), JsonObject(sectionName2JsonMap))
    }

    private fun buildQueryJsonObject(call: ApplicationCall): JsonObject {
        // 1. 提取查询参数条目，无参数时直接返回空 JSON 对象
        val queryEntries = call.request.queryParameters.entries()
        if (queryEntries.isEmpty()) {
            return JsonObject(emptyMap())
        }
        // 2. 单值参数映射为字符串原语，多值参数映射为 JSON 数组
        val queryParam2JsonMap = linkedMapOf<String, JsonElement>()
        for ((paramName, paramValues) in queryEntries) {
            queryParam2JsonMap[paramName] = if (paramValues.size <= 1) {
                JsonPrimitive(paramValues.firstOrNull().orEmpty())
            } else {
                JsonArray(paramValues.map { JsonPrimitive(it) })
            }
        }
        return JsonObject(queryParam2JsonMap)
    }

    private fun buildPathJsonObject(
        binding: Binding,
        resource: Any,
        queryParamNames: Set<String>,
    ): JsonObject {
        // 1. 使用资源序列化器将 Path 对象编码为 JSON 对象
        val encodedResource = runCatching {
            httpJson.encodeToJsonElement(binding.resource, resource)
        }.getOrNull()
        if (encodedResource !is JsonObject || encodedResource.isEmpty()) {
            return JsonObject(emptyMap())
        }
        // 2. 剔除已在 Query 中出现过的字段，仅保留纯路径参数
        val pathParam2JsonMap = linkedMapOf<String, JsonElement>()
        for ((paramName, paramElement) in encodedResource) {
            if (paramName !in queryParamNames) {
                pathParam2JsonMap[paramName] = paramElement
            }
        }
        return JsonObject(pathParam2JsonMap)
    }

    private fun buildRequestBodyElement(binding: Binding, requestBody: Any): JsonElement? {
        // 1. 无请求体（Unit）时返回 null
        if (requestBody === Unit) {
            return null
        }
        // 2. 优先使用注册的序列化器编码，失败则降级为字符串表示
        val requestSerializer = binding.requestSerializer
        if (requestSerializer != null) {
            val encodedBody = runCatching {
                httpJson.encodeToJsonElement(requestSerializer, requestBody)
            }.getOrNull()
            if (encodedBody != null) {
                return encodedBody
            }
        }
        return JsonPrimitive(requestBody.toString())
    }

    private fun formatResponseBody(binding: Binding, responseBody: Any): String {
        // 1. 空响应体（Unit）直接返回 "{}"
        if (responseBody === Unit) {
            return "{}"
        }
        // 2. 优先使用注册的序列化器编码为 JSON，失败则回退到 toString()
        val responseSerializer = binding.responseSerializer
        if (responseSerializer != null) {
            val encodedResponse = runCatching {
                httpJson.encodeToString(responseSerializer, responseBody)
            }.getOrNull()
            if (encodedResponse != null) {
                return encodedResponse
            }
        }
        return responseBody.toString()
    }

    private fun resolveErrorStatusCode(call: ApplicationCall, exception: Throwable): Int {
        val existingStatus = call.response.status()
        if (existingStatus != null) {
            return existingStatus.value
        }
        return when (exception) {
            is BadRequestException,
            is ContentTransformationException,
            -> HttpStatusCode.BadRequest.value
            is NotFoundException -> HttpStatusCode.NotFound.value
            else -> HttpStatusCode.InternalServerError.value
        }
    }

    private fun addCorsHeaders(call: ApplicationCall, methods: String) {
        call.response.header(HttpHeaders.AccessControlAllowOrigin, "*")
        call.response.header(HttpHeaders.AccessControlAllowMethods, methods)
        call.response.header(HttpHeaders.AccessControlAllowHeaders, "Content-Type, Authorization")
    }
}
