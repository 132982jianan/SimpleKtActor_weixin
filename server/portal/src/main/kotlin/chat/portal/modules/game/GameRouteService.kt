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

    /*
     功能：（Client HTTP GET /health -> Portal）查询集群各类型在线节点数量与健康状态。
     */
    fun getHealthStatus(): HealthResponse {
        return gameRouteManager.getHealthStatus()
    }

    /*
     功能：（Client HTTP GET /game -> Portal）轮询分配一个健康的 Game WebSocket 接入地址。
     */
    fun selectGameAddress(): GameAddressResponse {
        return gameRouteManager.selectGameAddress()
    }

    /*
     功能：（Client HTTP GET /games -> Portal）列出当前全部健康的 Game 接入节点列表。
     */
    fun listGames(): GameListResponse {
        return gameRouteManager.listGames()
    }
}
