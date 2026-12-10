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

    fun getNodeSubscriber(kind: NodeKind): NodeSubscriber {
        return nodeKind2SubscriberMap.getValue(kind)
    }

    suspend fun <S, R> call(
        kind: NodeKind,
        nodeId: NodeId,
        stubFactory: (RpcClient) -> S,
        block: suspend (S) -> R,
    ): R? {
        // 1. 按节点类型与 ID 获取目标节点的 RpcClient
        val client = getNodeSubscriber(kind).getRpcClient(nodeId)
        if (client == null) {
            return null
        }
        // 2. 构造强类型 Stub 并发起同步 RPC 调用，失败时记录告警并返回 null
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
        // 1. 获取目标节点的 RpcClient，未找到时直接忽略
        val client = getNodeSubscriber(kind).getRpcClient(nodeId)
        if (client == null) {
            return
        }
        // 2. 在独立 IO 协程中异步发起单向 RPC 调用并兜底捕获异常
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
    ): Map<NodeId, Result<R>> {
        return coroutineScope {
            // 1. 获取指定节点类型的全部在线 RpcClient
            val nodeId2RpcClientMap = getNodeSubscriber(kind).getAllClients()
            // 2. 为每个节点并发发起异步 RPC 调用并包装为 Result
            // 3. 等待全部节点返回并聚合为 NodeId 到 Result 的映射
            nodeId2RpcClientMap.entries.map { (nodeId, client) ->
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
    }

    fun <S> postAllByNodeKind(
        kind: NodeKind,
        stubFactory: (RpcClient) -> S,
        block: suspend (S) -> Unit,
    ) {
        // 1. 获取指定节点类型的全部在线 RpcClient
        val nodeId2RpcClientMap = getNodeSubscriber(kind).getAllClients()
        // 2. 遍历各节点在独立协程中异步广播单向 RPC 调用
        for ((nodeId, client) in nodeId2RpcClientMap) {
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

    private fun gameStub(client: RpcClient): GameRpcServiceGrpcKt.GameRpcServiceCoroutineStub {
        return GameRpcServiceGrpcKt.GameRpcServiceCoroutineStub(client.channel)
            .withDeadlineAfter(DEFAULT_TIMEOUT_SEC, TimeUnit.SECONDS)
    }

    private fun centerStub(client: RpcClient): CenterRpcServiceGrpcKt.CenterRpcServiceCoroutineStub {
        return CenterRpcServiceGrpcKt.CenterRpcServiceCoroutineStub(client.channel)
            .withDeadlineAfter(DEFAULT_TIMEOUT_SEC, TimeUnit.SECONDS)
    }

    private fun chatRoomStub(client: RpcClient): ChatRoomRpcServiceGrpcKt.ChatRoomRpcServiceCoroutineStub {
        return ChatRoomRpcServiceGrpcKt.ChatRoomRpcServiceCoroutineStub(client.channel)
            .withDeadlineAfter(DEFAULT_TIMEOUT_SEC, TimeUnit.SECONDS)
    }

    fun isCenterAvailable(): Boolean {
        return NacosServiceDiscovery.chooseSingle(NodeKind.center) != null
    }

    suspend fun <R> callCenter(
        block: suspend (CenterRpcServiceGrpcKt.CenterRpcServiceCoroutineStub) -> R,
    ): R? {
        val centerNode = NacosServiceDiscovery.chooseSingle(NodeKind.center)
        if (centerNode == null) {
            return null
        }
        return call(NodeKind.center, centerNode.nodeId, ::centerStub, block)
    }

    fun postCenter(
        block: suspend (CenterRpcServiceGrpcKt.CenterRpcServiceCoroutineStub) -> Unit,
    ) {
        val centerNode = NacosServiceDiscovery.chooseSingle(NodeKind.center)
        if (centerNode == null) {
            return
        }
        post(NodeKind.center, centerNode.nodeId, ::centerStub, block)
    }

    suspend fun <R> callChat(
        chatNodeId: NodeId,
        block: suspend (ChatRoomRpcServiceGrpcKt.ChatRoomRpcServiceCoroutineStub) -> R,
    ): R? {
        return call(NodeKind.chat, chatNodeId, ::chatRoomStub, block)
    }

    fun postChat(
        chatNodeId: NodeId,
        block: suspend (ChatRoomRpcServiceGrpcKt.ChatRoomRpcServiceCoroutineStub) -> Unit,
    ) {
        post(NodeKind.chat, chatNodeId, ::chatRoomStub, block)
    }

    suspend fun <R> callGame(
        gameNodeId: NodeId,
        block: suspend (GameRpcServiceGrpcKt.GameRpcServiceCoroutineStub) -> R,
    ): R? {
        return call(NodeKind.game, gameNodeId, ::gameStub, block)
    }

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
        // 1. 按进程名查找目标 Game 节点的 RpcClient，缺失时记录告警并返回
        val client = getNodeSubscriber(NodeKind.game).getRpcClientByName(gameProcessName)
        if (client == null) {
            logger.warn { "Cluster.postGameByName 未找到目标 Game 节点: gameId=$gameProcessName" }
            return
        }
        // 2. 在异步 IO 协程中发起单向 RPC 投递并兜底捕获异常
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
