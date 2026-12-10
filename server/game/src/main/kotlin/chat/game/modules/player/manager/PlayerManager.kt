package chat.game.modules.player.manager

import chat.common.actor.Actor
import chat.common.actor.ActorManagerService
import chat.common.db.DbPlayer
import chat.common.mongo.Db
import chat.common.rpc.Cluster
import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.game.clientMessage.registry.PlayerRequestRegistry
import chat.game.modules.player.model.Player
import chat.game.modules.player.model.PlayerActorId
import chat.game.modules.session.SessionService
import chat.proto.ErrorCode
import chat.proto.LoginReq
import chat.proto.LoginResp
import chat.proto.LogoutReq
import chat.proto.LogoutResp
import chat.proto.MsgId
import chat.rpc.proto.CenterLoginAsk
import chat.rpc.proto.CenterLogoutAsk
import chat.rpc.proto.CenterSessionDisconnectedAsk
import chat.rpc.proto.GamePlayerLoginAnswer
import chat.rpc.proto.GamePlayerLoginAsk
import chat.rpc.proto.GamePlayerOfflineAnswer
import chat.rpc.proto.GamePlayerOfflineAsk
import chat.rpc.proto.PlayerClientMsgAsk
import com.google.protobuf.MessageLite
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * PlayerActor 生命周期、MongoDB 玩家主档加载保存与客户端协议分发管理器（由 PlayerService 对外暴露）。
 */
object PlayerManager : IService {
    private val actorManagerService: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    private val playerRequestRegistry: PlayerRequestRegistry
        get() = SingletonFactory.getInst(PlayerRequestRegistry::class.java)

    private val sessionService: SessionService
        get() = SingletonFactory.getInst(SessionService::class.java)

    /*
     功能：（Game.AccountActor -> Game.PlayerActor）调用目标 PlayerActor 执行上线登记。
     */
    suspend fun callPlayerLogin(playerId: Long, ask: GamePlayerLoginAsk): GamePlayerLoginAnswer {
        val answer: GamePlayerLoginAnswer? = actorManagerService.callProto(PlayerActorId(playerId), ask)
        if (answer != null) {
            return answer
        }
        return GamePlayerLoginAnswer.newBuilder()
            .setOk(false)
            .setResponse(LoginResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("玩家服务暂不可用"))
            .build()
    }

    /*
     功能：（Game.AccountActor -> Game.PlayerActor）调用目标 PlayerActor 执行下线清理。
     */
    suspend fun callPlayerOffline(playerId: Long, ask: GamePlayerOfflineAsk): GamePlayerOfflineAnswer {
        val answer: GamePlayerOfflineAnswer? = actorManagerService.callProto(PlayerActorId(playerId), ask)
        if (answer != null) {
            return answer
        }
        return GamePlayerOfflineAnswer.newBuilder().setOk(true).build()
    }

    /*
     功能：（Game.AccountActor -> Game.PlayerActor）向目标 PlayerActor 邮箱投递客户端上行消息。
     */
    fun postPlayerClientMsg(playerId: Long, ask: PlayerClientMsgAsk) {
        actorManagerService.postProto(PlayerActorId(playerId), ask)
    }

    /*
     功能：（Game.PlayerActor -> Game.SessionActor）向当前玩家对应的会话投递下行协议包。
     */
    fun pushToClient(player: Player, msgId: MsgId, payload: MessageLite) {
        sessionService.postPush(player.sessionId, msgId, payload)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）加载或创建 MongoDB 玩家档案，向 Center 完成登录仲裁并推送登录响应。
     */
    suspend fun handlePlayerLogin(
        actor: Actor<PlayerActorId, Player>,
        ask: GamePlayerLoginAsk,
    ): GamePlayerLoginAnswer {
        // 1. 校验 Center 节点可用性，不可用时关闭未初始化 Actor 并通知会话断开
        if (!Cluster.isCenterAvailable()) {
            val unavailable = LoginResp.newBuilder()
                .setCode(ErrorCode.ErrServerUnavailable)
                .setMessage("中心服暂不可用，请稍后重试")
                .build()
            if (!actor.hasState()) {
                actor.close()
            }
            return GamePlayerLoginAnswer.newBuilder()
                .setOk(false)
                .setResponse(unavailable)
                .setKickConnection(true)
                .build()
        }

        // 2. 加载或构造玩家主档，并通过 Cluster RPC 向 Center 发起全局上线与顶号仲裁
        val dbPlayer = loadOrCreatePlayer(ask.playerId, ask.accountId, ask.loginName)
        val centerAnswer = Cluster.callCenter { stub ->
            stub.login(
                CenterLoginAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(ask.sessionId)
                    .setAccountId(ask.accountId)
                    .setPlayerId(dbPlayer._id)
                    .setRequest(
                        LoginReq.newBuilder()
                            .setLoginType(ask.loginType)
                            .setLoginName(ask.loginName),
                    )
                    .build(),
            )
        }

        // 3. 处理 Center 通信失败或仲裁拒绝（如顶号冲突），按指令清理 Actor 并返回失败结果
        if (centerAnswer == null) {
            val unavailable = LoginResp.newBuilder()
                .setCode(ErrorCode.ErrServerUnavailable)
                .setMessage("中心服通信失败，请稍后重试")
                .build()
            if (!actor.hasState()) {
                actor.close()
            }
            return GamePlayerLoginAnswer.newBuilder()
                .setOk(false)
                .setResponse(unavailable)
                .setKickConnection(true)
                .build()
        }

        if (!centerAnswer.bindSession) {
            if (centerAnswer.kickConnection) {
                actor.close()
            } else if (!actor.hasState()) {
                actor.close()
            }
            return GamePlayerLoginAnswer.newBuilder()
                .setOk(false)
                .setResponse(centerAnswer.response)
                .setKickConnection(centerAnswer.kickConnection)
                .build()
        }

        // 4. 仲裁通过后更新最近登录时间并落库，绑定 PlayerActor 状态且推送登录响应给客户端
        val updatedPlayer = dbPlayer.copy(lastLoginAt = System.currentTimeMillis())
        savePlayer(updatedPlayer)
        actor.state = Player(dbPlayer = updatedPlayer, sessionId = ask.sessionId)
        sessionService.postPush(ask.sessionId, MsgId.MsgLoginResp, centerAnswer.response)

        logger.info { "PlayerActor 登录成功: playerId=${updatedPlayer._id}, username=${updatedPlayer.username}, sessionId=${ask.sessionId}" }
        return GamePlayerLoginAnswer.newBuilder()
            .setOk(true)
            .setResponse(centerAnswer.response)
            .build()
    }

    /*
     功能：（Game.PlayerActor 内部执行）根据 msgId 从 PlayerRequestRegistry 路由至对应业务 Handler。
     */
    suspend fun dispatchPlayerClientMsg(actor: Actor<PlayerActorId, Player>, ask: PlayerClientMsgAsk) {
        // 1. 校验 PlayerActor 已挂载玩家状态，并按 msgId 匹配业务处理器
        if (!actor.hasState()) {
            return
        }
        val handler = playerRequestRegistry.find<Player>(ask.msgId)
        if (handler == null) {
            logger.warn { "未找到 Player 客户端处理器: playerId=${actor.state.playerId}, msgId=${ask.msgId}" }
            return
        }

        // 2. 反序列化请求体并在当前 PlayerActor 邮箱内执行业务处理
        handler.dispatchPlayerRequest(actor.state, ask.body)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor -> Game.SessionActor）向 Center 发起主动退出登录并通知会话回包断连。
     */
    suspend fun handleLogoutReq(player: Player, @Suppress("UNUSED_PARAMETER") request: LogoutReq) {
        // 1. 通知 Center 清理玩家全局在线态与群聊在线成员记录
        val answer = Cluster.callCenter { stub ->
            stub.logout(
                CenterLogoutAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .build(),
            )
        }

        // 2. 向本地 SessionActor 投递登出响应并断开当前连接
        val resp = answer?.response ?: LogoutResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("已退出登录").build()
        sessionService.postKick(player.sessionId, MsgId.MsgLogoutResp, resp, "client-logout")
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）按需通知 Center 清理在线态，回写玩家主档并关闭 PlayerActor。
     */
    suspend fun handlePlayerOffline(actor: Actor<PlayerActorId, Player>, ask: GamePlayerOfflineAsk): GamePlayerOfflineAnswer {
        // 1. 校验玩家状态已加载且 sessionId 匹配，避免过期连接误伤新会话
        if (!actor.hasState()) {
            actor.close()
            return GamePlayerOfflineAnswer.newBuilder().setOk(true).build()
        }
        val state = actor.state
        if (state.sessionId != ask.sessionId) {
            return GamePlayerOfflineAnswer.newBuilder().setOk(true).build()
        }

        // 2. 按需（如意外断线）上报 Center 清理全局在线记录与房间成员占位
        if (ask.reportToCenter) {
            Cluster.callCenter { stub ->
                stub.sessionDisconnected(
                    CenterSessionDisconnectedAsk.newBuilder()
                        .setGameId(sessionService.gameId)
                        .setSessionId(state.sessionId)
                        .setPlayerId(state.playerId)
                        .setReason(ask.reason)
                        .build(),
                )
            }
        }

        // 3. 回写玩家主档至 MongoDB 并关闭 PlayerActor
        savePlayer(state.dbPlayer)
        actor.close()
        logger.debug { "PlayerActor 已下线并保存: playerId=${state.playerId}, reason=${ask.reason}" }
        return GamePlayerOfflineAnswer.newBuilder().setOk(true).build()
    }

    /*
     功能：从 MongoDB 加载玩家主档；首次登录时仅在内存中构造新档，待 Center 登录成功后再统一落库（避免单次登录写库两次）。
     */
    private suspend fun loadOrCreatePlayer(playerId: Long, accountId: String, username: String): DbPlayer {
        val now = System.currentTimeMillis()
        val stored = Db.dbPlayer.findOne(playerId)
        if (stored != null) {
            return stored
        }
        val created = DbPlayer(_id = playerId, accountId = accountId, username = username, createdAt = now, lastLoginAt = now)
        logger.info { "初始化新玩家主档: playerId=$playerId, username=$username" }
        return created
    }

    /*
     功能：将玩家主档持久化写入 MongoDB。
     */
    private suspend fun savePlayer(player: DbPlayer) {
        Db.dbPlayer.replace(player)
    }
}
