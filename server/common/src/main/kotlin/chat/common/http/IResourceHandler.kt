package chat.common.http

import chat.common.service.IService
import io.ktor.server.routing.RoutingContext

/**
 * HTTP Controller 统一契约（对齐 SimpleKtActor IResourceHandler）：
 * 继承 IService，由 ServiceLifecycle 自动扫描登记到 SingletonFactory。
 */
interface IResourceHandler<Path : Any, Req : Any, Rep : Any> : IService {
    suspend fun handlerCall(ctx: RoutingContext, path: Path, req: Req): Rep
}
