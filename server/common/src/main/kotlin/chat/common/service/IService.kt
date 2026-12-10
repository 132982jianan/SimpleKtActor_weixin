package chat.common.service

/**
 * 单例组件统一生命周期契约（移植自 SimpleKtActor IService）。
 */
interface IService {
    fun getOrder(): Int {
        return EServiceOrder.DEFAULT.ordinal
    }

    fun onInit() {
    }

    suspend fun onAfterInit() {
    }

    suspend fun onShutdown() {
    }
}
