package chat.common.nacos

import chat.common.config.NodeKind
import chat.common.rpc.RpcClient
import io.github.oshai.kotlinlogging.KotlinLogging
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

private val logger = KotlinLogging.logger {}

/**
 * 节点 gRPC 连接池订阅器（移植自 SimpleKtActor NodeSubscriber）：
 * 订阅指定 NodeKind 的 Nacos 变化，懒刷新并复用未变更节点的 ManagedChannel，自动释放已下线节点连接。
 */
class NodeSubscriber(val nodeKind: NodeKind) {
    private data class CachedNode(
        val nodeInfo: NodeInfo,
        val client: RpcClient,
    )

    private val nodeId2CachedNodeMap = ConcurrentHashMap<NodeId, CachedNode>()
    private val refreshNeeded = AtomicBoolean(true)
    private val refreshLock = Any()

    init {
        NacosServiceDiscovery.subscribe(nodeKind) {
            refreshNeeded.set(true)
        }
    }

    private fun ensureFresh() {
        // 1. 双重检查刷新标记，避免高频读路径重复加锁重建
        if (!refreshNeeded.get()) {
            return
        }
        synchronized(refreshLock) {
            if (!refreshNeeded.compareAndSet(true, false)) {
                return
            }
            // 2. 对比最新服务发现结果，移除并关闭已下线节点的 gRPC 连接
            val discoveredNodeId2InfoMap = NacosServiceDiscovery.getNodes(nodeKind)
            val offlineNodeIdList = nodeId2CachedNodeMap.keys.filter { it !in discoveredNodeId2InfoMap.keys }
            for (offlineNodeId in offlineNodeIdList) {
                val removedCachedNode = nodeId2CachedNodeMap.remove(offlineNodeId)
                if (removedCachedNode != null) {
                    logger.info { "移除已下线节点 gRPC 连接: ${removedCachedNode.nodeInfo.processName}" }
                    removedCachedNode.client.close()
                }
            }
            // 3. 遍历在线节点，复用未变更连接，对新增或重启的节点重建 RpcClient
            for ((nodeId, nodeInfo) in discoveredNodeId2InfoMap) {
                if (nodeInfo.privateRpcPort <= 0) {
                    continue
                }
                val cached = nodeId2CachedNodeMap[nodeId]
                val sameEndpoint = cached != null &&
                    cached.nodeInfo.privateIp == nodeInfo.privateIp &&
                    cached.nodeInfo.privateRpcPort == nodeInfo.privateRpcPort &&
                    cached.nodeInfo.startInstant == nodeInfo.startInstant
                if (sameEndpoint) {
                    continue
                }
                cached?.client?.close()
                val newClient = RpcClient(nodeInfo.privateIp, nodeInfo.privateRpcPort, nodeInfo.processName)
                nodeId2CachedNodeMap[nodeId] = CachedNode(nodeInfo, newClient)
                logger.info { "建立节点 gRPC 连接: ${nodeInfo.processName} -> ${nodeInfo.privateIp}:${nodeInfo.privateRpcPort}" }
            }
        }
    }

    fun getRpcClient(nodeId: NodeId): RpcClient? {
        ensureFresh()
        return nodeId2CachedNodeMap[nodeId]?.client
    }

    fun getRpcClientByName(processName: String): RpcClient? {
        ensureFresh()
        return nodeId2CachedNodeMap.values.firstOrNull { it.nodeInfo.processName == processName }?.client
    }

    fun getAllClients(): Map<NodeId, RpcClient> {
        ensureFresh()
        return nodeId2CachedNodeMap.mapValues { it.value.client }
    }

    fun markStale() {
        refreshNeeded.set(true)
    }
}
