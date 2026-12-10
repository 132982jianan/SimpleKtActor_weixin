package chat.portal

import chat.common.CommonStart
import chat.common.config.RuntimeNodeConfig
import chat.common.http.KtorHttpServer
import chat.common.lifecycle.IServerStart
import chat.common.nacos.NacosClient
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * Portal 入口节点（单点）唯一启动类。
 */
object PortalStart : IServerStart {
    private var httpServer: KtorHttpServer? = null

    override suspend fun start(config: RuntimeNodeConfig) {
        val nodeInfo = CommonStart.start(config, "chat.portal")

        val server = KtorHttpServer(config.httpPort)
        server.start()
        httpServer = server

        NacosClient.registerCurrentNode(nodeInfo)
        logger.info {
            "Portal 节点启动完成: process=${nodeInfo.processName}, httpPort=${config.httpPort}, " +
                "endpoints=[GET /game, GET /games, GET /health]"
        }
    }

    override suspend fun stop() {
        NacosClient.deregisterCurrentNode()
        httpServer?.stop()
        httpServer = null
        CommonStart.stop()
        logger.info { "Portal 节点已停止" }
    }
}
