package chat.server

import chat.common.CommonStart
import chat.common.config.NodeKind
import chat.common.constant.ChatConstants
import chat.common.constant.PackageConstant
import chat.common.lifecycle.IServerStart
import chat.common.nacos.NacosClient
import chat.common.nacos.NodeId
import chat.common.service.SingletonFactory
import chat.server.modules.room.rpc.ChatRoomRpcServiceImpl
import io.github.oshai.kotlinlogging.KotlinLogging
import io.grpc.Server
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import java.util.concurrent.TimeUnit

private val logger = KotlinLogging.logger {}

/**
 * Chat 聊天房间服唯一启动类（可水平扩展 chat1 / chat2 / chat3 ...）。
 */
object ChatStart : IServerStart {
    private var grpcServer: Server? = null

    override suspend fun start(nodeId: NodeId) {
        // 1. 初始化公共基础设施并扫描注册 Chat 服务与 Actor 处理器
        val nodeInfo = CommonStart.start(NodeKind.chat, nodeId, PackageConstant.CHAT_SERVICES)
        val runtimeNodeConfig = CommonStart.runtimeNodeConfig
        val chatRoomRpcServiceImpl = SingletonFactory.getInst(ChatRoomRpcServiceImpl::class.java)

        // 2. 启动内部 gRPC 服务监听（挂载 ChatRoomRpcServiceImpl）
        val server = NettyServerBuilder.forPort(runtimeNodeConfig.grpcPort)
            .addService(chatRoomRpcServiceImpl)
            .keepAliveTime(ChatConstants.GRPC_KEEP_ALIVE_TIME_SEC, TimeUnit.SECONDS)
            .keepAliveTimeout(ChatConstants.GRPC_KEEP_ALIVE_TIMEOUT_SEC, TimeUnit.SECONDS)
            .permitKeepAliveWithoutCalls(true)
            .build()
            .start()
        grpcServer = server

        // 3. 将当前 Chat 节点注册至 Nacos 服务发现
        NacosClient.registerCurrentNode(nodeInfo)
        logger.info {
            "Chat 房间服启动完成: process=${nodeInfo.processName}, grpcPort=${runtimeNodeConfig.grpcPort}, privateIp=${runtimeNodeConfig.privateIp}"
        }
    }

    override suspend fun stop() {
        // 1. 先从 Nacos 注销当前节点，避免继续接收新路由请求
        NacosClient.deregisterCurrentNode()

        // 2. 优雅关闭内部 gRPC 服务，超时则强制终止
        val server = grpcServer
        if (server != null) {
            server.shutdown()
            if (!server.awaitTermination(ChatConstants.GRPC_SHUTDOWN_TIMEOUT_SEC, TimeUnit.SECONDS)) {
                server.shutdownNow()
            }
        }
        grpcServer = null

        // 3. 停止公共基础设施（Actor、MongoDB 与 Nacos 客户端）
        CommonStart.stop()
        logger.info { "Chat 房间服已停止" }
    }
}
