package chat.common.service

/**
 * 业务 Actor 消息处理器注册契约（移植自 SimpleKtActor IActorHandler）。
 */
interface IActorHandler : IService {
    fun registerHandlers()

    override suspend fun onAfterInit() {
        registerHandlers()
    }
}
