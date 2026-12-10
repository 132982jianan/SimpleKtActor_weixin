package chat.common.lifecycle

import chat.common.nacos.NodeId

/**
 * 节点生命周期统一接口（portal / game / center / chat 均实现此接口并由 chat.ApplicationKt 调度）。
 */
interface IServerStart {
    suspend fun start(nodeId: NodeId)
    suspend fun stop()
}
