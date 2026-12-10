package chat.portal.modules.game.controller

import chat.common.http.HttpEndpoint
import chat.common.http.HttpVerb
import chat.common.http.IResourceHandler
import chat.common.service.SingletonFactory
import chat.portal.modules.game.GameRouteService
import chat.portal.modules.game.model.GameAddressResponse
import io.ktor.resources.Resource
import io.ktor.server.routing.RoutingContext
import kotlinx.serialization.Serializable

/**
 * 校验集群就绪状态，轮询选出供客户端直连的 Game WebSocket 地址。
 */
@HttpEndpoint(HttpVerb.GET)
object GameAddressController : IResourceHandler<GameAddressController.Path, Unit, GameAddressResponse> {
    private val gameRouteService: GameRouteService
        get() = SingletonFactory.getInst(GameRouteService::class.java)

    @Serializable
    @Resource("/game")
    class Path

    override suspend fun handlerCall(ctx: RoutingContext, path: Path, req: Unit): GameAddressResponse {
        return gameRouteService.selectGameAddress()
    }
}
