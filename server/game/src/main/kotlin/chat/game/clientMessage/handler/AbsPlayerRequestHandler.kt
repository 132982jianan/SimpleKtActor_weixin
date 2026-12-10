package chat.game.clientMessage.handler

import chat.common.service.IService
import chat.proto.MsgId
import com.google.protobuf.ByteString
import com.google.protobuf.InvalidProtocolBufferException
import com.google.protobuf.Message
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.reflect.full.allSupertypes
import kotlin.reflect.jvm.jvmErasure

private val logger = KotlinLogging.logger {}

/**
 * Game 客户端请求处理器基类（移植自 SimpleKtActor AbsPlayerRequestHandler）：
 * Owner 决定在哪个 Actor 邮箱执行，Request 泛型自动推导反序列化器与 MsgId。
 */
abstract class AbsPlayerRequestHandler<Owner : Any, Request : Message> : IService {
    private val handlerType = javaClass.kotlin.allSupertypes.single { it.classifier == AbsPlayerRequestHandler::class }
    val ownerType = requireNotNull(handlerType.arguments[0].type)
    private val requestClass = requireNotNull(handlerType.arguments[1].type).jvmErasure.java

    @Suppress("UNCHECKED_CAST")
    private val defaultRequest = requestClass.getMethod("getDefaultInstance").invoke(null) as Request
    private val requestParser = defaultRequest.parserForType
    val msgId: MsgId = MsgId.valueOf("Msg" + defaultRequest.descriptorForType.name)

    @Suppress("UNCHECKED_CAST")
    suspend fun dispatchPlayerRequest(owner: Owner, body: ByteString): Boolean {
        // 1. 使用泛型推导的 Protobuf Parser 反序列化请求体，格式异常时直接拦截
        val request = try {
            requestParser.parseFrom(body) as Request
        } catch (ex: InvalidProtocolBufferException) {
            logger.warn(ex) { "客户端请求反序列化失败: msgId=$msgId, bytes=${body.size()}" }
            return false
        }

        // 2. 在目标 Actor 邮箱上下文内派发至子类业务处理方法
        handlePlayerRequest(owner, request)
        return true
    }

    abstract suspend fun handlePlayerRequest(owner: Owner, request: Request)
}
