package chat.game

import chat.common.CommonStart
import chat.common.config.NodeKind
import chat.common.config.RuntimeNodeConfig
import chat.common.lifecycle.IServerStart
import chat.common.nacos.NacosClient
import chat.common.nacos.NacosServiceDiscovery
import chat.common.service.SingletonFactory
import chat.game.modules.network.GameWsServer
import chat.game.modules.rpc.GameRpcServiceImpl
import chat.game.modules.session.SessionService
import io.github.oshai.kotlinlogging.KotlinLogging
import io.grpc.Server
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import java.util.concurrent.TimeUnit

private val logger = KotlinLogging.logger {}

/**
 * Game 接入与业务节点唯一启动类（可水平扩展 game1 / game2 / game3 ...）。
 */
object GameStart : IServerStart {
    private var grpcServer: Server? = null
    private var wsServer: GameWsServer? = null

    override suspend fun start(config: RuntimeNodeConfig) {
        val nodeInfo = CommonStart.start(config, "chat.game")

        val sessionService = SingletonFactory.getInst(SessionService::class.java)
        val gameRpcService = SingletonFactory.getInst(GameRpcServiceImpl::class.java)
        sessionService.configureGameId(config.nodeName)

        // 当 Center 全局节点不可用时，主动通知并断开当前 Game 上的全部连接
        NacosServiceDiscovery.subscribe(NodeKind.center) {
            if (NacosServiceDiscovery.getNodes(NodeKind.center).isEmpty()) {
                sessionService.disconnectAllServerUnavailable("中心服已离线，连接已断开，请稍后重新登录")
            }
        }

        val rpc = NettyServerBuilder.forPort(config.grpcPort)
            .addService(gameRpcService)
            .keepAliveTime(30, TimeUnit.SECONDS)
            .keepAliveTimeout(10, TimeUnit.SECONDS)
            .permitKeepAliveWithoutCalls(true)
            .build()
            .start()
        grpcServer = rpc

        val ws = GameWsServer(port = config.wsPort, wsPath = config.wsPath)
        ws.start()
        wsServer = ws

        NacosClient.registerCurrentNode(nodeInfo)
        logger.info {
            "Game 节点启动完成: process=${nodeInfo.processName}, wsPort=${config.wsPort}, grpcPort=${config.grpcPort}, " +
                "public=${config.publicIp}:${config.wsPort}"
        }
    }

    override suspend fun stop() {
        NacosClient.deregisterCurrentNode()
        wsServer?.stop()
        wsServer = null

        grpcServer?.let { server ->
            server.shutdown()
            if (!server.awaitTermination(5, TimeUnit.SECONDS)) {
                server.shutdownNow()
            }
        }
        grpcServer = null

        CommonStart.stop()
        logger.info { "Game 节点已停止" }
    }
}
