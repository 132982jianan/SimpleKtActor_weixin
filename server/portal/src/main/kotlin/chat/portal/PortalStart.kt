package chat.portal

import chat.common.CommonStart
import chat.common.config.NodeKind
import chat.common.constant.PackageConstant
import chat.common.http.KtorHttpServer
import chat.common.lifecycle.IServerStart
import chat.common.nacos.NacosClient
import chat.common.nacos.NodeId
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * Portal 入口节点（单点）唯一启动类。
 */
object PortalStart : IServerStart {
    private var ktorHttpServer: KtorHttpServer? = null

    override suspend fun start(nodeId: NodeId) {
        // 1. 初始化公共基础设施并扫描注册 Portal 路由与控制器
        val nodeInfo = CommonStart.start(NodeKind.portal, nodeId, PackageConstant.PORTAL_SERVICES)
        val runtimeNodeConfig = CommonStart.runtimeNodeConfig

        // 2. 启动 Ktor HTTP 服务暴露 /game、/games、/health 接口
        val server = KtorHttpServer(runtimeNodeConfig.httpPort)
        server.start()
        ktorHttpServer = server

        // 3. 将当前 Portal 节点注册至 Nacos 服务发现
        NacosClient.registerCurrentNode(nodeInfo)
        logger.info {
            "Portal 节点启动完成: process=${nodeInfo.processName}, httpPort=${runtimeNodeConfig.httpPort}, " +
                "endpoints=[GET /game, GET /games, GET /health]"
        }
    }

    override suspend fun stop() {
        // 1. 从 Nacos 注销当前 Portal 节点
        NacosClient.deregisterCurrentNode()
        // 2. 停止 Ktor HTTP 服务监听
        ktorHttpServer?.stop()
        ktorHttpServer = null
        // 3. 释放公共基础设施资源
        CommonStart.stop()
        logger.info { "Portal 节点已停止" }
    }
}
