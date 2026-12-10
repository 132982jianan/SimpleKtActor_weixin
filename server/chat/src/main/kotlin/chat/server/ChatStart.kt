package chat.server

import chat.common.CommonStart
import chat.common.config.RuntimeNodeConfig
import chat.common.lifecycle.IServerStart
import chat.common.nacos.NacosClient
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

    override suspend fun start(config: RuntimeNodeConfig) {
        val nodeInfo = CommonStart.start(config, "chat.server")
        val rpcService = SingletonFactory.getInst(ChatRoomRpcServiceImpl::class.java)

        val server = NettyServerBuilder.forPort(config.grpcPort)
            .addService(rpcService)
            .keepAliveTime(30, TimeUnit.SECONDS)
            .keepAliveTimeout(10, TimeUnit.SECONDS)
            .permitKeepAliveWithoutCalls(true)
            .build()
            .start()
        grpcServer = server

        NacosClient.registerCurrentNode(nodeInfo)
        logger.info {
            "Chat 房间服启动完成: process=${nodeInfo.processName}, grpcPort=${config.grpcPort}, privateIp=${config.privateIp}"
        }
    }

    override suspend fun stop() {
        NacosClient.deregisterCurrentNode()
        grpcServer?.let { server ->
            server.shutdown()
            if (!server.awaitTermination(5, TimeUnit.SECONDS)) {
                server.shutdownNow()
            }
        }
        grpcServer = null
        CommonStart.stop()
        logger.info { "Chat 房间服已停止" }
    }
}
