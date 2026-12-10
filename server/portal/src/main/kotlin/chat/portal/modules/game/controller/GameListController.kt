package chat.portal.modules.game.controller

import chat.common.http.HttpEndpoint
import chat.common.http.HttpVerb
import chat.common.http.IResourceHandler
import chat.common.service.SingletonFactory
import chat.portal.modules.game.GameRouteService
import chat.portal.modules.game.model.GameListResponse
import io.ktor.resources.Resource
import io.ktor.server.routing.RoutingContext
import kotlinx.serialization.Serializable

/**
 * 查询当前已注册的全部健康 Game 节点列表。
 */
@HttpEndpoint(HttpVerb.GET)
object GameListController : IResourceHandler<GameListController.Path, Unit, GameListResponse> {
    private val gameRouteService: GameRouteService
        get() = SingletonFactory.getInst(GameRouteService::class.java)

    @Serializable
    @Resource("/games")
    class Path

    override suspend fun handlerCall(ctx: RoutingContext, path: Path, req: Unit): GameListResponse {
        return gameRouteService.listGames()
    }
}
