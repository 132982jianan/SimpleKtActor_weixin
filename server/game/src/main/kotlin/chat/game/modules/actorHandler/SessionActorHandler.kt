package chat.game.modules.actorHandler

import chat.common.actor.ActorManagerService
import chat.common.service.IActorHandler
import chat.common.service.SingletonFactory
import chat.game.modules.session.SessionService
import chat.game.modules.session.model.SessionActorId
import chat.game.modules.session.model.SessionActorState
import chat.rpc.proto.SessionClientMsgAnswer
import chat.rpc.proto.SessionClientMsgAsk
import chat.rpc.proto.SessionConnectedAnswer
import chat.rpc.proto.SessionConnectedAsk
import chat.rpc.proto.SessionDisconnectedAnswer
import chat.rpc.proto.SessionDisconnectedAsk
import chat.rpc.proto.SessionKickAnswer
import chat.rpc.proto.SessionKickAsk
import chat.rpc.proto.SessionPushAnswer
import chat.rpc.proto.SessionPushAsk
import chat.rpc.proto.SessionShutdownAnswer
import chat.rpc.proto.SessionShutdownAsk
import io.github.oshai.kotlinlogging.KotlinLogging

/*
 功能：SessionActor 的消息注册入口（严格对齐 SimpleKtActor SessionActorHandler）。
 */
class SessionActorHandler : IActorHandler {
    private val logger = KotlinLogging.logger {}

    private val sessionService: SessionService
        get() = SingletonFactory.getInst(SessionService::class.java)

    private val actorManagerService: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    override fun registerHandlers() {
        actorManagerService.serve<SessionActorId, SessionActorState> {

            /*******************玩家请求*******************/

            // 功能：（WebSocket 上行）心跳/登录走 Session Handler，其余已登录业务投递 AccountActor。
            protoRequest<SessionClientMsgAsk, SessionClientMsgAnswer> { actor ->
                sessionService.dispatchSessionRequest(actor, this)
                SessionClientMsgAnswer.newBuilder().setOk(true).build()
            }

            /*******************非玩家请求*******************/

            // 功能：（GameClientHandler.channelActive -> SessionActor）启动绑定 Netty 连接的本地会话 Actor。
            protoSpawn<SessionConnectedAsk, SessionConnectedAnswer> { actor ->
                logger.debug { "SessionActor 上线: ${actor.actorId}" }
                SessionConnectedAnswer.newBuilder().setOk(true).build()
            }

            // 功能：（GameRpc / PlayerActor -> SessionActor）将下行协议帧写到客户端连接。
            protoRequest<SessionPushAsk, SessionPushAnswer> { actor ->
                sessionService.pushClientBytes(actor.state, this)
                SessionPushAnswer.newBuilder().setOk(true).build()
            }

            // 功能：（GameRpc / PlayerActor -> SessionActor）下发登出/顶号通知并关闭连接，结束会话 Actor。
            protoRequest<SessionKickAsk, SessionKickAnswer> { actor ->
                sessionService.kickSession(actor, this)
                SessionKickAnswer.newBuilder().setOk(true).build()
            }

            // 功能：（GameClientHandler.channelInactive -> SessionActor）连接关闭时释放账号并结束会话 Actor。
            protoRequest<SessionDisconnectedAsk, SessionDisconnectedAnswer> { actor ->
                sessionService.closeDisconnectedSession(actor, reason)
                SessionDisconnectedAnswer.newBuilder().setOk(true).build()
            }

            // 功能：（停服或中心服不可用 -> SessionActor）通知客户端下线并关闭会话 Actor。
            protoRequest<SessionShutdownAsk, SessionShutdownAnswer> { actor ->
                sessionService.shutdownSession(actor, reason)
                SessionShutdownAnswer.newBuilder().setOk(true).build()
            }
        }
    }

    override suspend fun onShutdown() {
        actorManagerService.finalizeProto(
            SessionActorId::class,
            SessionShutdownAsk.newBuilder().setReason("服务器正在关闭维护").build(),
        )
    }
}
