package chat.common.rpc

import chat.common.config.NodeKind
import chat.common.nacos.NacosServiceDiscovery
import chat.common.nacos.NodeId
import chat.common.nacos.NodeSubscriber
import chat.rpc.proto.CenterRpcServiceGrpcKt
import chat.rpc.proto.ChatRoomRpcServiceGrpcKt
import chat.rpc.proto.GameRpcServiceGrpcKt
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private val logger = KotlinLogging.logger {}

/**
 * 集群跨进程 gRPC 通信统一门面（移植自 SimpleKtActor Cluster）：
 * - callCenter / postCenter：调用全局单点 Center 节点
 * - callChat / postChat：按 chatNodeId 调用指定水平扩展 Chat 房间服节点
 * - callGame / postGame / postGameByName / postAllGame：调用指定或全部 Game 接入节点
 */
object Cluster {
    private const val DEFAULT_TIMEOUT_SEC: Long = 10L
    private val postScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineName("cluster-rpc-post"))

    private val nodeKind2SubscriberMap: Map<NodeKind, NodeSubscriber> by lazy {
        NodeKind.entries.associateWith { kind -> NodeSubscriber(kind) }
    }

    fun getNodeSubscriber(kind: NodeKind): NodeSubscriber =
        nodeKind2SubscriberMap.getValue(kind)

    suspend fun <S, R> call(
        kind: NodeKind,
        nodeId: NodeId,
        stubFactory: (RpcClient) -> S,
        block: suspend (S) -> R,
    ): R? {
        val client = getNodeSubscriber(kind).getRpcClient(nodeId) ?: return null
        return try {
            block(stubFactory(client))
        } catch (ex: Exception) {
            logger.warn(ex) { "Cluster.call 失败: kind=$kind, nodeId=$nodeId" }
            null
        }
    }

    fun <S> post(
        kind: NodeKind,
        nodeId: NodeId,
        stubFactory: (RpcClient) -> S,
        block: suspend (S) -> Unit,
    ) {
        val client = getNodeSubscriber(kind).getRpcClient(nodeId) ?: return
        postScope.launch {
            try {
                block(stubFactory(client))
            } catch (ex: Exception) {
                logger.warn(ex) { "Cluster.post 失败: kind=$kind, nodeId=$nodeId" }
            }
        }
    }

    suspend fun <S, R> callAllByNodeKind(
        kind: NodeKind,
        stubFactory: (RpcClient) -> S,
        block: suspend (S) -> R,
    ): Map<NodeId, Result<R>> = coroutineScope {
        val clients = getNodeSubscriber(kind).getAllClients()
        clients.entries.map { (nodeId, client) ->
            async {
                val res = try {
                    Result.success(block(stubFactory(client)))
                } catch (ex: Exception) {
                    Result.failure(ex)
                }
                nodeId to res
            }
        }.awaitAll().toMap()
    }

    fun <S> postAllByNodeKind(
        kind: NodeKind,
        stubFactory: (RpcClient) -> S,
        block: suspend (S) -> Unit,
    ) {
        val clients = getNodeSubscriber(kind).getAllClients()
        for ((nodeId, client) in clients) {
            postScope.launch {
                try {
                    block(stubFactory(client))
                } catch (ex: Exception) {
                    logger.warn(ex) { "Cluster.postAllByNodeKind 失败: kind=$kind, nodeId=$nodeId" }
                }
            }
        }
    }

    // ==================== 强类型便捷 call / post API ====================

    private fun gameStub(client: RpcClient): GameRpcServiceGrpcKt.GameRpcServiceCoroutineStub =
        GameRpcServiceGrpcKt.GameRpcServiceCoroutineStub(client.channel)
            .withDeadlineAfter(DEFAULT_TIMEOUT_SEC, TimeUnit.SECONDS)

    private fun centerStub(client: RpcClient): CenterRpcServiceGrpcKt.CenterRpcServiceCoroutineStub =
        CenterRpcServiceGrpcKt.CenterRpcServiceCoroutineStub(client.channel)
            .withDeadlineAfter(DEFAULT_TIMEOUT_SEC, TimeUnit.SECONDS)

    private fun chatRoomStub(client: RpcClient): ChatRoomRpcServiceGrpcKt.ChatRoomRpcServiceCoroutineStub =
        ChatRoomRpcServiceGrpcKt.ChatRoomRpcServiceCoroutineStub(client.channel)
            .withDeadlineAfter(DEFAULT_TIMEOUT_SEC, TimeUnit.SECONDS)

    fun isCenterAvailable(): Boolean = NacosServiceDiscovery.chooseSingle(NodeKind.center) != null

    suspend fun <R> callCenter(
        block: suspend (CenterRpcServiceGrpcKt.CenterRpcServiceCoroutineStub) -> R,
    ): R? {
        val centerNode = NacosServiceDiscovery.chooseSingle(NodeKind.center) ?: return null
        return call(NodeKind.center, centerNode.nodeId, ::centerStub, block)
    }

    fun postCenter(
        block: suspend (CenterRpcServiceGrpcKt.CenterRpcServiceCoroutineStub) -> Unit,
    ) {
        val centerNode = NacosServiceDiscovery.chooseSingle(NodeKind.center) ?: return
        post(NodeKind.center, centerNode.nodeId, ::centerStub, block)
    }

    suspend fun <R> callChat(
        chatNodeId: NodeId,
        block: suspend (ChatRoomRpcServiceGrpcKt.ChatRoomRpcServiceCoroutineStub) -> R,
    ): R? = call(NodeKind.chat, chatNodeId, ::chatRoomStub, block)

    fun postChat(
        chatNodeId: NodeId,
        block: suspend (ChatRoomRpcServiceGrpcKt.ChatRoomRpcServiceCoroutineStub) -> Unit,
    ) {
        post(NodeKind.chat, chatNodeId, ::chatRoomStub, block)
    }

    suspend fun <R> callGame(
        gameNodeId: NodeId,
        block: suspend (GameRpcServiceGrpcKt.GameRpcServiceCoroutineStub) -> R,
    ): R? = call(NodeKind.game, gameNodeId, ::gameStub, block)

    fun postGame(
        gameNodeId: NodeId,
        block: suspend (GameRpcServiceGrpcKt.GameRpcServiceCoroutineStub) -> Unit,
    ) {
        post(NodeKind.game, gameNodeId, ::gameStub, block)
    }

    fun postGameByName(
        gameProcessName: String,
        block: suspend (GameRpcServiceGrpcKt.GameRpcServiceCoroutineStub) -> Unit,
    ) {
        val client = getNodeSubscriber(NodeKind.game).getRpcClientByName(gameProcessName) ?: run {
            logger.warn { "Cluster.postGameByName 未找到目标 Game 节点: gameId=$gameProcessName" }
            return
        }
        postScope.launch {
            try {
                block(gameStub(client))
            } catch (ex: Exception) {
                logger.warn(ex) { "Cluster.postGameByName 失败: gameId=$gameProcessName" }
            }
        }
    }

    fun postAllGame(
        block: suspend (GameRpcServiceGrpcKt.GameRpcServiceCoroutineStub) -> Unit,
    ) {
        postAllByNodeKind(NodeKind.game, ::gameStub, block)
    }
}
