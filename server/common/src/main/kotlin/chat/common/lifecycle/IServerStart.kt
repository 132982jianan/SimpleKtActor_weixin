package chat.common.lifecycle

import chat.common.config.RuntimeNodeConfig

/**
 * 节点生命周期统一接口（chat / gate 均实现此接口并由 chat.ApplicationKt 调度）。
 */
interface IServerStart {
    suspend fun start(config: RuntimeNodeConfig)
    suspend fun stop()
}
