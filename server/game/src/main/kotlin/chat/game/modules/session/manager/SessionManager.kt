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
    private val actorManagerService: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    private val playerRequestRegistry: PlayerRequestRegistry
        get() = SingletonFactory.getInst(PlayerRequestRegistry::class.java)

    private val accountService: AccountService
        get() = SingletonFactory.getInst(AccountService::class.java)

    @Volatile
    var gameId: String = "game1"
        private set

    /*
     功能：记录当前 Game 节点进程名（如 game1）。
     */
    fun configureGameId(id: String) {
        gameId = id
    }

    /*
     功能：（Game.GameClientHandler -> Game.SessionActor）Netty 建连时启动绑定该 Channel 的 SessionActor。
     */
    fun postSessionConnected(sessionId: Long, channel: Channel) {
        val state = SessionActorState(sessionId, channel)
        actorManagerService.postProto(
            SessionActorId(sessionId),
            SessionConnectedAsk.newBuilder().setSessionId(sessionId).build(),
            initialState = state,
        )
    }

    /*
     功能：（Game.GameClientHandler -> Game.SessionActor）Netty 断连时投递会话断连清理消息。
     */
    fun postSessionDisconnected(sessionId: Long, reason: String) {
        actorManagerService.postProto(
            SessionActorId(sessionId),
            SessionDisconnectedAsk.newBuilder().setReason(reason).build(),
        )
    }

    /*
     功能：（Game.GameClientHandler -> Game.SessionActor）将客户端上行协议包投递至 SessionActor 邮箱。
     */
    fun postSessionClientMsg(sessionId: Long, ask: SessionClientMsgAsk) {
        actorManagerService.postProto(SessionActorId(sessionId), ask)
    }

    /*
     功能：（Center/Chat/Game.PlayerActor -> Game.SessionActor）向指定在线会话投递下行字节包。
     */
    fun postPush(sessionId: Long, msgId: MsgId, body: ByteString): Boolean {
        return actorManagerService.postProto(
            SessionActorId(sessionId),
            SessionPushAsk.newBuilder().setMsgId(msgId).setBody(body).build(),
        ) != null
    }

    /*
     功能：（Game.PlayerActor -> Game.SessionActor）向指定在线会话投递下行 Protobuf 消息。
     */
    fun postPush(sessionId: Long, msgId: MsgId, payload: MessageLite): Boolean {
        return postPush(sessionId, msgId, payload.toByteString())
    }

    /*
     功能：（Center/Chat -> Game.SessionActor）向本 Game 全部在线会话广播下行字节包。
     */
    fun broadcastPush(msgId: MsgId, body: ByteString): Int {
        return actorManagerService.broadcastProto<SessionActorId, SessionPushAsk>(
            SessionPushAsk.newBuilder().setMsgId(msgId).setBody(body).build(),
        )
    }

    /*
     功能：（Center/Game.PlayerActor -> Game.SessionActor）向指定会话投递踢出字节包并关闭连接。
     */
    fun postKick(sessionId: Long, msgId: MsgId, body: ByteString, reason: String): Boolean {
        return actorManagerService.postProto(
            SessionActorId(sessionId),
            SessionKickAsk.newBuilder().setMsgId(msgId).setBody(body).setReason(reason).build(),
        ) != null
    }

    /*
     功能：（Game.PlayerActor -> Game.SessionActor）向指定会话投递踢出 Protobuf 消息并关闭连接。
     */
    fun postKick(sessionId: Long, msgId: MsgId, payload: MessageLite, reason: String): Boolean {
        return postKick(sessionId, msgId, payload.toByteString(), reason)
    }

    /*
     功能：（GameStart Nacos 订阅 -> Game.SessionActor）中心服不可用时广播关闭本节点全部客户端会话。
     */
    fun disconnectAllServerUnavailable(message: String) {
        actorManagerService.broadcastProto<SessionActorId, SessionShutdownAsk>(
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
        // 1. 优先匹配 Session 级本地处理器（如心跳、登录），命中则直接执行
        val state = actor.state
        val sessionHandler = playerRequestRegistry.find<SessionActorState>(ask.msgId)
        if (sessionHandler != null) {
            sessionHandler.dispatchPlayerRequest(state, ask.body)
            return
        }

        // 2. 其余业务请求要求会话已绑定账号，未登录请求直接拦截丢弃
        val boundAccountId = state.accountId
        if (boundAccountId.isNullOrBlank()) {
            logger.debug { "拦截未登录客户端请求: sessionId=${state.sessionId}, msgId=${ask.msgId}" }
            return
        }

        // 3. 将已登录会话的业务上行包投递至对应 AccountActor 继续路由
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

    /*
     功能：（Client WS -> Game.SessionActor）响应客户端心跳包并回传服务端时间戳。
     */
    fun handleHeartBeat(state: SessionActorState, req: HeartBeatReq) {
        val resp = HeartBeatResp.newBuilder()
            .setClientTime(req.clientTime)
            .setServerTime(System.currentTimeMillis())
            .build()
        writeToChannel(state, MsgId.MsgHeartBeatResp, resp.toByteString())
    }

    /*
     功能：（Game.SessionActor -> Game.AccountActor）校验并提交登录请求，成功后绑定会话与账号/玩家 ID。
     */
    suspend fun handleLogin(state: SessionActorState, req: LoginReq) {
        // 1. 规范化登录类型与用户名，拼装全局唯一的 accountId
        val loginType = if (req.loginType == LoginType.LoginUnknown) {
            LoginType.LoginDebug
        } else {
            req.loginType
        }
        val loginName = req.loginName.trim()
        val accountId = "${loginType.name}_$loginName"

        // 2. 挂起调用 AccountActor 执行账号加载、PlayerActor 拉起与 Center 登录仲裁
        val answer = accountService.callAccountLogin(
            accountId,
            GameAccountLoginAsk.newBuilder()
                .setAccountId(accountId)
                .setLoginType(loginType)
                .setLoginName(loginName)
                .setSessionId(state.sessionId)
                .build(),
        )

        // 3. 登录成功则绑定会话归属；失败时按顶号断连或普通错误回包处理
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

    /*
     功能：（Game.SessionActor -> Client WS）将下行协议字节帧写入客户端连接通道。
     */
    fun pushClientBytes(state: SessionActorState, ask: SessionPushAsk) {
        writeToChannel(state, ask.msgId, ask.body)
    }

    /*
     功能：（Game.SessionActor -> Game.AccountActor / Client WS）向客户端发送踢出通知后关闭连接并释放账号占位。
     */
    fun kickSession(actor: Actor<SessionActorId, SessionActorState>, ask: SessionKickAsk) {
        // 1. 标记会话已踢出并解除账号绑定，通知 AccountActor 释放本地占位（无需重复上报 Center）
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

        // 2. 若连接仍活跃，则向客户端刷写踢出/登出通知包并在发送后关闭通道
        if (state.channel.isActive) {
            val packet = ProtoPacket.buildClientMsg(ask.msgId.number, ask.body)
            state.channel.writeAndFlush(packet).addListener(ChannelFutureListener.CLOSE)
        }

        // 3. 关闭当前 SessionActor 释放内存
        actor.close()
    }

    /*
     功能：（Game.SessionActor -> Client WS）停服或中心服不可用时下发强制下线通知并关闭会话。
     */
    fun shutdownSession(actor: Actor<SessionActorId, SessionActorState>, reason: String) {
        // 1. 构造服务不可用强制下线推送包
        val push = AccountLogoutPush.newBuilder()
            .setReason(LogoutReason.LogoutServerUnavailable)
            .setMessage(reason.ifBlank { "服务暂不可用，连接已断开" })
            .build()

        // 2. 复用踢出流程通知客户端并关闭当前会话 Actor
        kickSession(
            actor,
            SessionKickAsk.newBuilder()
                .setMsgId(MsgId.MsgAccountLogoutPush)
                .setBody(push.toByteString())
                .setReason("server-unavailable")
                .build(),
        )
    }

    /*
     功能：（Game.SessionActor -> Game.AccountActor）客户端断连时通知账号释放并关闭当前会话 Actor。
     */
    fun closeDisconnectedSession(actor: Actor<SessionActorId, SessionActorState>, reason: String) {
        // 1. 解除账号绑定，若非踢出导致的被动断连则通知 AccountActor 清理占位并上报 Center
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

        // 2. 关闭当前 SessionActor
        actor.close()
    }

    /*
     功能：将协议包封装为 ClientMsg 并异步刷写到活跃的 Netty 通道。
     */
    private fun writeToChannel(state: SessionActorState, msgId: MsgId, body: ByteString) {
        if (!state.channel.isActive) {
            return
        }
        state.channel.writeAndFlush(ProtoPacket.buildClientMsg(msgId.number, body))
    }
}
