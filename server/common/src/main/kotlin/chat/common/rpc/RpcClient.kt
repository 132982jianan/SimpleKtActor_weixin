package chat.common.rpc

import chat.common.constant.ChatConstants
import io.github.oshai.kotlinlogging.KotlinLogging
import io.grpc.ManagedChannel
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder
import kotlinx.coroutines.delay
import java.io.Closeable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private val logger = KotlinLogging.logger {}

/**
 * gRPC 客户端通道封装（移植自 SimpleKtActor RpcClient），支持统一连接池与优雅停机关闭。
 */
class RpcClient(
    val host: String,
    val port: Int,
    val targetNodeName: String = "$host:$port",
) : Closeable {
    val channel: ManagedChannel = NettyChannelBuilder
        .forAddress(host, port)
        .usePlaintext()
        .maxInboundMessageSize(ChatConstants.GRPC_MAX_INBOUND_MESSAGE_SIZE)
        .keepAliveTime(ChatConstants.GRPC_KEEP_ALIVE_TIME_SEC, TimeUnit.SECONDS)
        .keepAliveTimeout(ChatConstants.GRPC_KEEP_ALIVE_TIMEOUT_SEC, TimeUnit.SECONDS)
        .keepAliveWithoutCalls(true)
        .build()

    init {
        activeClientSet.add(this)
    }

    override fun close() {
        activeClientSet.remove(this)
        if (!channel.isShutdown) {
            channel.shutdown()
        }
    }

    companion object {
        private val activeClientSet = ConcurrentHashMap.newKeySet<RpcClient>()

        suspend fun closeAll() {
            // 1. 快照当前全部活跃客户端并清空注册表，依次触发优雅关闭
            val activeClientList = activeClientSet.toList()
            activeClientSet.clear()
            for (client in activeClientList) {
                client.channel.shutdown()
            }
            // 2. 在停机超时窗口内轮询等待所有 ManagedChannel 完全终止
            val deadline = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(ChatConstants.GRPC_SHUTDOWN_TIMEOUT_SEC)
            while (System.currentTimeMillis() < deadline) {
                if (activeClientList.all { it.channel.isTerminated }) {
                    return
                }
                delay(50)
            }
            // 3. 对超时仍未结束的通道执行强制关闭 shutdownNow
            for (client in activeClientList) {
                if (!client.channel.isTerminated) {
                    logger.warn { "强制关闭未结束 gRPC 通道: ${client.host}:${client.port}" }
                    client.channel.shutdownNow()
                }
            }
        }
    }
}
