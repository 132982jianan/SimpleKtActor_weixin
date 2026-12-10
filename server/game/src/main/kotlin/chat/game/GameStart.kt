package chat.game

import chat.common.CommonStart
import chat.common.config.NodeKind
import chat.common.config.NodeLaunchArgs
import chat.common.constant.ChatConstants
import chat.common.constant.PackageConstant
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
    private var gameWsServer: GameWsServer? = null

    override suspend fun start(launchArgs: NodeLaunchArgs) {
        // 1. 初始化公共基础设施，扫描注册 Game 服务并配置当前节点标识
        val nodeInfo = CommonStart.start(launchArgs, PackageConstant.GAME_SERVICES)
        val runtimeNodeConfig = CommonStart.runtimeNodeConfig

        val sessionService = SingletonFactory.getInst(SessionService::class.java)
        val gameRpcServiceImpl = SingletonFactory.getInst(GameRpcServiceImpl::class.java)
        sessionService.configureGameId(runtimeNodeConfig.nodeName)

        // 2. 订阅 Nacos Center 节点变更，中心服不可用时主动断开本节点全部客户端连接
        NacosServiceDiscovery.subscribe(NodeKind.center) {
            if (NacosServiceDiscovery.getNodes(NodeKind.center).isEmpty()) {
                sessionService.disconnectAllServerUnavailable("中心服已离线，连接已断开，请稍后重新登录")
            }
        }

        // 3. 启动内部 gRPC 服务接收 Center/Chat 下发的推送与踢人指令
        val server = NettyServerBuilder.forPort(runtimeNodeConfig.grpcPort)
            .addService(gameRpcServiceImpl)
            .keepAliveTime(ChatConstants.GRPC_KEEP_ALIVE_TIME_SEC, TimeUnit.SECONDS)
            .keepAliveTimeout(ChatConstants.GRPC_KEEP_ALIVE_TIMEOUT_SEC, TimeUnit.SECONDS)
            .permitKeepAliveWithoutCalls(true)
            .build()
            .start()
        grpcServer = server

        // 4. 启动 Netty WebSocket 服务端接收客户端加密连接
        val wsServer = GameWsServer(port = runtimeNodeConfig.wsPort, wsPath = runtimeNodeConfig.wsPath)
        wsServer.start()
        gameWsServer = wsServer

        // 5. 将当前 Game 节点注册至 Nacos 服务发现对外提供接入
        NacosClient.registerCurrentNode(nodeInfo)
        logger.info {
            "Game 节点启动完成: process=${nodeInfo.processName}, wsPort=${runtimeNodeConfig.wsPort}, grpcPort=${runtimeNodeConfig.grpcPort}, " +
                "public=${runtimeNodeConfig.publicIp}:${runtimeNodeConfig.wsPort}"
        }
    }

    override suspend fun stop() {
        // 1. 从 Nacos 注销当前节点，停止接受 Portal 新连接分配
        NacosClient.deregisterCurrentNode()

        // 2. 停止 Netty WebSocket 监听服务
        gameWsServer?.stop()
        gameWsServer = null

        // 3. 优雅关闭内部 gRPC 服务，超时则强制终止
        val server = grpcServer
        if (server != null) {
            server.shutdown()
            if (!server.awaitTermination(ChatConstants.GRPC_SHUTDOWN_TIMEOUT_SEC, TimeUnit.SECONDS)) {
                server.shutdownNow()
            }
        }
        grpcServer = null

        // 4. 停止公共基础设施（触发各 Actor 停机收尾并关闭数据库与 Nacos）
        CommonStart.stop()
        logger.info { "Game 节点已停止" }
    }
}
