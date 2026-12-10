package chat.common.nacos

import chat.common.config.NodeKind
import com.alibaba.nacos.api.naming.listener.Event
import com.alibaba.nacos.api.naming.listener.EventListener
import com.alibaba.nacos.api.naming.listener.NamingEvent
import com.alibaba.nacos.api.naming.pojo.Instance
import io.github.oshai.kotlinlogging.KotlinLogging
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

private val logger = KotlinLogging.logger {}

/**
 * Nacos 服务发现管理器（对齐 SimpleKtActor NacosServiceDiscovery）：
 * 监听各 NodeKind 的健康实例变化，提供轮询选择、单节点选择与变更订阅。
 */
object NacosServiceDiscovery {
    fun interface Subscriber {
        fun onNodesChanged(kind: NodeKind)
    }

    private val nodeKind2NodeInfoMap = ConcurrentHashMap<NodeKind, Map<NodeId, NodeInfo>>()
    private val nodeKind2SubscriberListMap = ConcurrentHashMap<NodeKind, CopyOnWriteArrayList<Subscriber>>()
    private val nodeKind2RoundRobinCounterMap = ConcurrentHashMap<NodeKind, AtomicInteger>()

    suspend fun start(kinds: List<NodeKind> = NodeKind.entries) {
        if (!NacosClient.config.enabled) {
            return
        }
        val naming = NacosClient.namingService ?: throw IllegalStateException("Nacos NamingService 未初始化")
        val group = NacosClient.config.group
        for (kind in kinds) {
            val initialInstances = NacosClient.awaitStartup("查询 $kind 节点") {
                naming.getAllInstances(kind.name, group)
            }
            refreshInstances(kind, initialInstances)

            val listener = object : EventListener {
                override fun onEvent(event: Event) {
                    if (event is NamingEvent) {
                        refreshInstances(kind, event.instances)
                    }
                }
            }
            NacosClient.awaitStartup("订阅 $kind 节点") {
                naming.subscribe(kind.name, group, listener)
                Unit
            }
        }
        logger.info { "Nacos 服务发现启动完成，监听节点类型: ${kinds.joinToString()}" }
    }

    private fun refreshInstances(kind: NodeKind, instances: List<Instance>) {
        val healthyMap = linkedMapOf<NodeId, NodeInfo>()
        for (nacosInstance in instances) {
            if (!nacosInstance.isHealthy || !nacosInstance.isEnabled || nacosInstance.weight <= 0.0) {
                continue
            }
            val nodeInfo = NodeInfo.fromNacosInstance(kind, nacosInstance) ?: continue
            healthyMap[nodeInfo.nodeId] = nodeInfo
        }
        nodeKind2NodeInfoMap[kind] = healthyMap.toMap()
        logger.info {
            "Nacos 实例列表更新: kind=$kind, count=${healthyMap.size}, nodes=${healthyMap.values.map { it.processName }}"
        }
        nodeKind2SubscriberListMap[kind]?.forEach { subscriber ->
            subscriber.onNodesChanged(kind)
        }
    }

    fun subscribe(kind: NodeKind, subscriber: Subscriber) {
        nodeKind2SubscriberListMap.computeIfAbsent(kind) { CopyOnWriteArrayList() }.add(subscriber)
    }

    fun getNodes(kind: NodeKind): Map<NodeId, NodeInfo> =
        nodeKind2NodeInfoMap[kind] ?: emptyMap()

    fun getNode(kind: NodeKind, nodeId: NodeId): NodeInfo? =
        nodeKind2NodeInfoMap[kind]?.get(nodeId)

    /**
     * 按节点编号轮询选择一个健康节点（用于 Portal 分配 Game 节点）。
     */
    fun chooseRoundRobin(kind: NodeKind): NodeInfo? {
        val sortedNodes = getNodes(kind).values.sortedBy { it.nodeId.id }
        if (sortedNodes.isEmpty()) {
            return null
        }
        val counter = nodeKind2RoundRobinCounterMap.computeIfAbsent(kind) { AtomicInteger(0) }
        val index = (counter.getAndIncrement() and Int.MAX_VALUE) % sortedNodes.size
        return sortedNodes[index]
    }

    /**
     * 获取唯一节点（如 chat），返回按 id 排序后的第一个健康实例。
     */
    fun chooseSingle(kind: NodeKind): NodeInfo? =
        getNodes(kind).values.minByOrNull { it.nodeId.id }

    /**
     * 供单元测试注入或重置本地节点快照，同时通知所有订阅者刷新连接池。
     */
    fun overrideNodesForTest(kind: NodeKind, nodes: List<NodeInfo>) {
        nodeKind2NodeInfoMap[kind] = nodes.associateBy { it.nodeId }
        nodeKind2RoundRobinCounterMap.remove(kind)
        nodeKind2SubscriberListMap[kind]?.forEach { it.onNodesChanged(kind) }
    }

    fun clearForTest() {
        nodeKind2NodeInfoMap.clear()
        nodeKind2RoundRobinCounterMap.clear()
        for (kind in NodeKind.entries) {
            nodeKind2SubscriberListMap[kind]?.forEach { it.onNodesChanged(kind) }
        }
    }
}
