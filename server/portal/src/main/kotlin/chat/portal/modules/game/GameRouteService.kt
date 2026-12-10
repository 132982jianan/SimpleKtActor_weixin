package chat.portal.modules.game

import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.portal.modules.game.manager.GameRouteManager
import chat.portal.modules.game.model.GameAddressResponse
import chat.portal.modules.game.model.GameListResponse
import chat.portal.modules.game.model.HealthResponse

/**
 * Portal 节点分配与健康检查对外领域服务入口（SingletonFactory 依赖注入）。
 */
object GameRouteService : IService {
    private val gameRouteManager: GameRouteManager
        get() = SingletonFactory.getInst(GameRouteManager::class.java)

    fun getHealthStatus(): HealthResponse = gameRouteManager.getHealthStatus()

    fun selectGameAddress(): GameAddressResponse = gameRouteManager.selectGameAddress()

    fun listGames(): GameListResponse = gameRouteManager.listGames()
}
