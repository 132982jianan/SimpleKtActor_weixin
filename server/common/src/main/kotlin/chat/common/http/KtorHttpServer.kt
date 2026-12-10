package chat.common.http

import chat.common.service.SingletonFactory
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.resources.Resources
import io.ktor.server.routing.routing

/**
 * Portal HTTP 监听器（严格对齐 SimpleKtActor KtorHttpServer）：
 * 自动从 SingletonFactory 装配全部已扫描的 IResourceHandler Controller。
 */
class KtorHttpServer(port: Int) {
    private val embeddedHttpServer = embeddedServer(Netty, port = port) {
        // 1. 安装类型安全路由 Resources 与 JSON 内容协商插件
        install(Resources)
        install(ContentNegotiation) {
            json(HttpHandlerRegistry.httpJson)
        }
        // 2. 从 SingletonFactory 获取全部 IResourceHandler 并统一注册路由
        routing {
            HttpHandlerRegistry.install(this, SingletonFactory.getInstances(IResourceHandler::class.java))
        }
    }

    suspend fun start() {
        embeddedHttpServer.startSuspend(wait = false)
    }

    suspend fun stop() {
        embeddedHttpServer.stopSuspend(1000L, 3000L)
    }
}
