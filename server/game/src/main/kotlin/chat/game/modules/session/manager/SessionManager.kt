package chat.game.modules.session.manager

import chat.common.actor.Actor
import chat.common.actor.ActorManagerService
import chat.common.proto.ProtoPacket
import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.game.clientMessage.registry.PlayerRequestRegistry
import chat.game.modules.account.AccountService
import chat.game.modules.session.model.SessionActorId
import chat.game.modules.session.model.SessionActorState
import chat.proto.AccountLogoutPush
import chat.proto.HeartBeatReq
import chat.proto.HeartBeatResp
import chat.proto.LoginReq
import chat.proto.LoginResp
import chat.proto.LoginType
import chat.proto.LogoutReason
import chat.proto.MsgId
import chat.rpc.proto.GameAccountLoginAsk
import chat.rpc.proto.GameAccountLogoutAsk
import chat.rpc.proto.GameClientMsgAsk
import chat.rpc.proto.SessionClientMsgAsk
import chat.rpc.proto.SessionConnectedAsk
import chat.rpc.proto.SessionDisconnectedAsk
import chat.rpc.proto.SessionKickAsk
import chat.rpc.proto.SessionPushAsk
import chat.rpc.proto.SessionShutdownAsk
import com.google.protobuf.ByteString
import com.google.protobuf.MessageLite
import io.github.oshai.kotlinlogging.KotlinLogging
import io.netty.channel.Channel
import io.netty.channel.ChannelFutureListener

private val logger = KotlinLogging.logger {}

/**
 * SessionActor 生命周期与客户端连接收发管理器（由 SessionService 对外暴露）。
 */
object SessionManager : IService {
    private val actorManager: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    private val requestRegistry: PlayerRequestRegistry
        get() = SingletonFactory.getInst(PlayerRequestRegistry::class.java)

    private val accountService: AccountService
        get() = SingletonFactory.getInst(AccountService::class.java)

    @Volatile
    var gameId: String = "game1"
        private set

    fun configureGameId(id: String) {
        gameId = id
    }

    fun postSessionConnected(sessionId: Long, channel: Channel) {
        val state = SessionActorState(sessionId, channel)
        actorManager.postProto(
            SessionActorId(sessionId),
            SessionConnectedAsk.newBuilder().setSessionId(sessionId).build(),
            initialState = state,
        )
    }

    fun postSessionDisconnected(sessionId: Long, reason: String) {
        actorManager.postProto(
            SessionActorId(sessionId),
            SessionDisconnectedAsk.newBuilder().setReason(reason).build(),
        )
    }

    fun postSessionClientMsg(sessionId: Long, ask: SessionClientMsgAsk) {
        actorManager.postProto(SessionActorId(sessionId), ask)
    }

    fun postPush(sessionId: Long, msgId: MsgId, body: ByteString): Boolean =
        actorManager.postProto(
            SessionActorId(sessionId),
            SessionPushAsk.newBuilder().setMsgId(msgId).setBody(body).build(),
        ) != null

    fun postPush(sessionId: Long, msgId: MsgId, payload: MessageLite): Boolean =
        postPush(sessionId, msgId, payload.toByteString())

    fun broadcastPush(msgId: MsgId, body: ByteString): Int =
        actorManager.broadcastProto<SessionActorId, SessionPushAsk>(
            SessionPushAsk.newBuilder().setMsgId(msgId).setBody(body).build(),
        )

    fun postKick(sessionId: Long, msgId: MsgId, body: ByteString, reason: String): Boolean =
        actorManager.postProto(
            SessionActorId(sessionId),
            SessionKickAsk.newBuilder().setMsgId(msgId).setBody(body).setReason(reason).build(),
        ) != null

    fun postKick(sessionId: Long, msgId: MsgId, payload: MessageLite, reason: String): Boolean =
        postKick(sessionId, msgId, payload.toByteString(), reason)

    fun disconnectAllServerUnavailable(message: String) {
        actorManager.broadcastProto<SessionActorId, SessionShutdownAsk>(
            SessionShutdownAsk.newBuilder().setReason(message).build(),
        )
    }

    /**
     * 在 SessionActor 邮箱内分发客户端请求：
     * - 属于 SessionActorState 的 Handler（心跳/登录）直接由 PlayerRequestRegistry 分发执行
     * - 其余请求校验已登录后投递给对应 AccountActor
     */
    suspend fun dispatchSessionRequest(
        actor: Actor<SessionActorId, SessionActorState>,
        ask: SessionClientMsgAsk,
    ) {
        val state = actor.state
        val sessionHandler = requestRegistry.find<SessionActorState>(ask.msgId)
        if (sessionHandler != null) {
            sessionHandler.dispatchPlayerRequest(state, ask.body)
            return
        }

        val boundAccountId = state.accountId
        if (boundAccountId.isNullOrBlank()) {
            logger.debug { "拦截未登录客户端请求: sessionId=${state.sessionId}, msgId=${ask.msgId}" }
            return
        }

        accountService.postClientMsg(
            boundAccountId,
            GameClientMsgAsk.newBuilder()
                .setAccountId(boundAccountId)
                .setSessionId(state.sessionId)
                .setMsgId(ask.msgId)
                .setBody(ask.body)
                .build(),
        )
    }

    fun handleHeartBeat(state: SessionActorState, req: HeartBeatReq) {
        val resp = HeartBeatResp.newBuilder()
            .setClientTime(req.clientTime)
            .setServerTime(System.currentTimeMillis())
            .build()
        writeToChannel(state, MsgId.MsgHeartBeatResp, resp.toByteString())
    }

    suspend fun handleLogin(state: SessionActorState, req: LoginReq) {
        val loginType = if (req.loginType == LoginType.LoginUnknown) LoginType.LoginDebug else req.loginType
        val loginName = req.loginName.trim()
        val accountId = "${loginType.name}_$loginName"

        val answer = accountService.callAccountLogin(
            accountId,
            GameAccountLoginAsk.newBuilder()
                .setAccountId(accountId)
                .setLoginType(loginType)
                .setLoginName(loginName)
                .setSessionId(state.sessionId)
                .build(),
        )

        if (answer.ok) {
            state.accountId = accountId
            state.playerId = answer.playerId
            return
        }

        if (answer.kickConnection) {
            state.kicked = true
            val failResp = LoginResp.newBuilder()
                .setCode(answer.errorCode)
                .setMessage(answer.message)
                .build()
            if (state.channel.isActive) {
                state.channel
                    .writeAndFlush(ProtoPacket.buildClientMsg(MsgId.MsgLoginResp.number, failResp.toByteString()))
                    .addListener(ChannelFutureListener.CLOSE)
            }
            return
        }

        if (answer.message.isNotBlank()) {
            val failResp = LoginResp.newBuilder()
                .setCode(answer.errorCode)
                .setMessage(answer.message)
                .build()
            writeToChannel(state, MsgId.MsgLoginResp, failResp.toByteString())
        }
    }

    fun pushClientBytes(state: SessionActorState, ask: SessionPushAsk) {
        writeToChannel(state, ask.msgId, ask.body)
    }

    fun kickSession(actor: Actor<SessionActorId, SessionActorState>, ask: SessionKickAsk) {
        val state = actor.state
        state.kicked = true
        val boundAccountId = state.accountId
        state.accountId = null
        if (!boundAccountId.isNullOrBlank()) {
            accountService.postAccountLogout(
                boundAccountId,
                GameAccountLogoutAsk.newBuilder()
                    .setAccountId(boundAccountId)
                    .setSessionId(state.sessionId)
                    .setReason(ask.reason)
                    .setReportToCenter(false)
                    .build(),
            )
        }
        if (state.channel.isActive) {
            val packet = ProtoPacket.buildClientMsg(ask.msgId.number, ask.body)
            state.channel.writeAndFlush(packet).addListener(ChannelFutureListener.CLOSE)
        }
        actor.close()
    }

    fun shutdownSession(actor: Actor<SessionActorId, SessionActorState>, reason: String) {
        val push = AccountLogoutPush.newBuilder()
            .setReason(LogoutReason.LogoutServerUnavailable)
            .setMessage(reason.ifBlank { "服务暂不可用，连接已断开" })
            .build()
        kickSession(
            actor,
            SessionKickAsk.newBuilder()
                .setMsgId(MsgId.MsgAccountLogoutPush)
                .setBody(push.toByteString())
                .setReason("server-unavailable")
                .build(),
        )
    }

    fun closeDisconnectedSession(actor: Actor<SessionActorId, SessionActorState>, reason: String) {
        val state = actor.state
        val boundAccountId = state.accountId
        state.accountId = null
        if (!state.kicked && !boundAccountId.isNullOrBlank()) {
            accountService.postAccountLogout(
                boundAccountId,
                GameAccountLogoutAsk.newBuilder()
                    .setAccountId(boundAccountId)
                    .setSessionId(state.sessionId)
                    .setReason(reason)
                    .setReportToCenter(true)
                    .build(),
            )
        }
        actor.close()
    }

    private fun writeToChannel(state: SessionActorState, msgId: MsgId, body: ByteString) {
        if (!state.channel.isActive) return
        state.channel.writeAndFlush(ProtoPacket.buildClientMsg(msgId.number, body))
    }
}
