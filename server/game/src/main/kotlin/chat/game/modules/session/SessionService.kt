package chat.game.modules.session

import chat.common.actor.Actor
import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.game.modules.session.manager.SessionManager
import chat.game.modules.session.model.SessionActorId
import chat.game.modules.session.model.SessionActorState
import chat.proto.HeartBeatReq
import chat.proto.LoginReq
import chat.proto.MsgId
import chat.rpc.proto.SessionClientMsgAsk
import chat.rpc.proto.SessionKickAsk
import chat.rpc.proto.SessionPushAsk
import com.google.protobuf.ByteString
import com.google.protobuf.MessageLite
import io.netty.channel.Channel

/**
 * Session 领域服务对外唯一入口（SingletonFactory 注入 SessionManager）。
 */
object SessionService : IService {
    private val manager: SessionManager
        get() = SingletonFactory.getInst(SessionManager::class.java)

    val gameId: String
        get() = manager.gameId

    fun configureGameId(id: String) = manager.configureGameId(id)

    fun postSessionActorConnected(sessionId: Long, channel: Channel) =
        manager.postSessionConnected(sessionId, channel)

    fun postSessionActorDisconnected(sessionId: Long, reason: String = "ws-closed") =
        manager.postSessionDisconnected(sessionId, reason)

    fun postSessionActorClientMsg(sessionId: Long, ask: SessionClientMsgAsk) =
        manager.postSessionClientMsg(sessionId, ask)

    fun postPush(sessionId: Long, msgId: MsgId, body: ByteString): Boolean =
        manager.postPush(sessionId, msgId, body)

    fun postPush(sessionId: Long, msgId: MsgId, payload: MessageLite): Boolean =
        manager.postPush(sessionId, msgId, payload)

    fun broadcastPush(msgId: MsgId, body: ByteString): Int =
        manager.broadcastPush(msgId, body)

    fun postKick(sessionId: Long, msgId: MsgId, body: ByteString, reason: String): Boolean =
        manager.postKick(sessionId, msgId, body, reason)

    fun postKick(sessionId: Long, msgId: MsgId, payload: MessageLite, reason: String): Boolean =
        manager.postKick(sessionId, msgId, payload, reason)

    fun disconnectAllServerUnavailable(message: String) =
        manager.disconnectAllServerUnavailable(message)

    suspend fun dispatchSessionRequest(actor: Actor<SessionActorId, SessionActorState>, ask: SessionClientMsgAsk) =
        manager.dispatchSessionRequest(actor, ask)

    fun handleHeartBeat(state: SessionActorState, req: HeartBeatReq) =
        manager.handleHeartBeat(state, req)

    suspend fun handleLogin(state: SessionActorState, req: LoginReq) =
        manager.handleLogin(state, req)

    fun pushClientBytes(state: SessionActorState, ask: SessionPushAsk) =
        manager.pushClientBytes(state, ask)

    fun kickSession(actor: Actor<SessionActorId, SessionActorState>, ask: SessionKickAsk) =
        manager.kickSession(actor, ask)

    fun shutdownSession(actor: Actor<SessionActorId, SessionActorState>, reason: String) =
        manager.shutdownSession(actor, reason)

    fun closeDisconnectedSession(actor: Actor<SessionActorId, SessionActorState>, reason: String) =
        manager.closeDisconnectedSession(actor, reason)
}
