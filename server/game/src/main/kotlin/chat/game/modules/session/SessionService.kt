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
    private val sessionManager: SessionManager
        get() = SingletonFactory.getInst(SessionManager::class.java)

    val gameId: String
        get() = sessionManager.gameId

    /*
     功能：配置当前 Game 节点进程标识（如 game1）。
     */
    fun configureGameId(id: String) {
        sessionManager.configureGameId(id)
    }

    /*
     功能：（Game.GameClientHandler -> Game.SessionActor）建连时创建并启动绑定 Netty Channel 的 SessionActor。
     */
    fun postSessionActorConnected(sessionId: Long, channel: Channel) {
        sessionManager.postSessionConnected(sessionId, channel)
    }

    /*
     功能：（Game.GameClientHandler -> Game.SessionActor）连接断开时投递会话断连清理消息。
     */
    fun postSessionActorDisconnected(sessionId: Long, reason: String = "ws-closed") {
        sessionManager.postSessionDisconnected(sessionId, reason)
    }

    /*
     功能：（Game.GameClientHandler -> Game.SessionActor）将客户端上行业务包投递至 SessionActor 邮箱。
     */
    fun postSessionActorClientMsg(sessionId: Long, ask: SessionClientMsgAsk) {
        sessionManager.postSessionClientMsg(sessionId, ask)
    }

    /*
     功能：（Center/Chat/Game.PlayerActor -> Game.SessionActor）向指定在线会话投递下行字节包。
     */
    fun postPush(sessionId: Long, msgId: MsgId, body: ByteString): Boolean {
        return sessionManager.postPush(sessionId, msgId, body)
    }

    /*
     功能：（Game.PlayerActor -> Game.SessionActor）向指定在线会话投递下行 Protobuf 消息。
     */
    fun postPush(sessionId: Long, msgId: MsgId, payload: MessageLite): Boolean {
        return sessionManager.postPush(sessionId, msgId, payload)
    }

    /*
     功能：（Center/Chat -> Game.SessionActor）向本 Game 节点全部在线会话广播下行字节包。
     */
    fun broadcastPush(msgId: MsgId, body: ByteString): Int {
        return sessionManager.broadcastPush(msgId, body)
    }

    /*
     功能：（Center/Game.PlayerActor -> Game.SessionActor）向指定会话投递踢出字节包并关闭连接。
     */
    fun postKick(sessionId: Long, msgId: MsgId, body: ByteString, reason: String): Boolean {
        return sessionManager.postKick(sessionId, msgId, body, reason)
    }

    /*
     功能：（Game.PlayerActor -> Game.SessionActor）向指定会话投递踢出 Protobuf 消息并关闭连接。
     */
    fun postKick(sessionId: Long, msgId: MsgId, payload: MessageLite, reason: String): Boolean {
        return sessionManager.postKick(sessionId, msgId, payload, reason)
    }

    /*
     功能：（GameStart Nacos 订阅 -> Game.SessionActor）中心服不可用时广播断开本节点全部客户端会话。
     */
    fun disconnectAllServerUnavailable(message: String) {
        sessionManager.disconnectAllServerUnavailable(message)
    }

    /*
     功能：（Game.SessionActor -> Game.AccountActor）分发客户端上行请求：心跳/登录本地处理，其余转发 AccountActor。
     */
    suspend fun dispatchSessionRequest(actor: Actor<SessionActorId, SessionActorState>, ask: SessionClientMsgAsk) {
        sessionManager.dispatchSessionRequest(actor, ask)
    }

    /*
     功能：（Client WS -> Game.SessionActor）直接响应客户端心跳保活请求。
     */
    fun handleHeartBeat(state: SessionActorState, req: HeartBeatReq) {
        sessionManager.handleHeartBeat(state, req)
    }

    /*
     功能：（Game.SessionActor -> Game.AccountActor）处理客户端登录请求并绑定会话与账号/玩家映射。
     */
    suspend fun handleLogin(state: SessionActorState, req: LoginReq) {
        sessionManager.handleLogin(state, req)
    }

    /*
     功能：（Game.SessionActor -> Client WS）将下行协议字节包写入客户端 Netty 通道。
     */
    fun pushClientBytes(state: SessionActorState, ask: SessionPushAsk) {
        sessionManager.pushClientBytes(state, ask)
    }

    /*
     功能：（Game.SessionActor -> Game.AccountActor / Client WS）下发踢出通知、关闭连接并释放账号占位。
     */
    fun kickSession(actor: Actor<SessionActorId, SessionActorState>, ask: SessionKickAsk) {
        sessionManager.kickSession(actor, ask)
    }

    /*
     功能：（Game.SessionActor -> Client WS）停服或中心服不可用时向客户端发送下线通知并关闭会话。
     */
    fun shutdownSession(actor: Actor<SessionActorId, SessionActorState>, reason: String) {
        sessionManager.shutdownSession(actor, reason)
    }

    /*
     功能：（Game.SessionActor -> Game.AccountActor）连接意外断开时释放绑定账号并关闭会话 Actor。
     */
    fun closeDisconnectedSession(actor: Actor<SessionActorId, SessionActorState>, reason: String) {
        sessionManager.closeDisconnectedSession(actor, reason)
    }
}
