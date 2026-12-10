package chat.portal.modules.game.controller

import chat.common.http.HttpEndpoint
import chat.common.http.HttpVerb
import chat.common.http.IResourceHandler
import chat.common.service.SingletonFactory
import chat.portal.modules.game.GameRouteService
import chat.portal.modules.game.model.HealthResponse
import io.ktor.resources.Resource
import io.ktor.server.routing.RoutingContext
import kotlinx.serialization.Serializable

/**
 * 返回 Portal 及集群核心节点健康概览。
 */
@HttpEndpoint(HttpVerb.GET)
object HealthController : IResourceHandler<HealthController.Path, Unit, HealthResponse> {
    private val gameRouteService: GameRouteService
        get() = SingletonFactory.getInst(GameRouteService::class.java)

    @Serializable
    @Resource("/health")
    class Path

    override suspend fun handlerCall(ctx: RoutingContext, path: Path, req: Unit): HealthResponse {
        return gameRouteService.getHealthStatus()
    }
}
