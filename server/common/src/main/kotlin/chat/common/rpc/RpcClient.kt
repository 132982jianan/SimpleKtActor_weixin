package chat.common.rpc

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
        .maxInboundMessageSize(16 * 1024 * 1024)
        .keepAliveTime(30, TimeUnit.SECONDS)
        .keepAliveTimeout(10, TimeUnit.SECONDS)
        .keepAliveWithoutCalls(true)
        .build()

    init {
        activeClients.add(this)
    }

    override fun close() {
        activeClients.remove(this)
        if (!channel.isShutdown) {
            channel.shutdown()
        }
    }

    companion object {
        private val activeClients = ConcurrentHashMap.newKeySet<RpcClient>()

        suspend fun closeAll() {
            val snapshot = activeClients.toList()
            activeClients.clear()
            for (client in snapshot) {
                client.channel.shutdown()
            }
            val deadline = System.currentTimeMillis() + 5_000L
            while (System.currentTimeMillis() < deadline) {
                if (snapshot.all { it.channel.isTerminated }) {
                    return
                }
                delay(50)
            }
            for (client in snapshot) {
                if (!client.channel.isTerminated) {
                    logger.warn { "强制关闭未结束 gRPC 通道: ${client.host}:${client.port}" }
                    client.channel.shutdownNow()
                }
            }
        }
    }
}
