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
import java.util.concurrent.ConcurrentHashMap

private val logger = KotlinLogging.logger {}

/**
 * PlayerActor 生命周期、MongoDB 玩家主档加载保存与客户端协议分发管理器（由 PlayerService 对外暴露）。
 */
object PlayerManager : IService {
    private val actorManager: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    private val requestRegistry: PlayerRequestRegistry
        get() = SingletonFactory.getInst(PlayerRequestRegistry::class.java)

    private val sessionService: SessionService
        get() = SingletonFactory.getInst(SessionService::class.java)

    private val memoryPlayers = ConcurrentHashMap<Long, DbPlayer>()

    suspend fun callPlayerLogin(playerId: Long, ask: GamePlayerLoginAsk): GamePlayerLoginAnswer =
        actorManager.callProto(PlayerActorId(playerId), ask)
            ?: GamePlayerLoginAnswer.newBuilder()
                .setOk(false)
                .setResponse(LoginResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("玩家服务暂不可用"))
                .build()

    suspend fun callPlayerOffline(playerId: Long, ask: GamePlayerOfflineAsk): GamePlayerOfflineAnswer =
        actorManager.callProto(PlayerActorId(playerId), ask)
            ?: GamePlayerOfflineAnswer.newBuilder().setOk(true).build()

    fun postPlayerClientMsg(playerId: Long, ask: PlayerClientMsgAsk) {
        actorManager.postProto(PlayerActorId(playerId), ask)
    }

    fun pushToClient(player: Player, msgId: MsgId, payload: MessageLite) {
        sessionService.postPush(player.sessionId, msgId, payload)
    }

    suspend fun handlePlayerLogin(
        actor: Actor<PlayerActorId, Player>,
        ask: GamePlayerLoginAsk,
    ): GamePlayerLoginAnswer {
        if (!Cluster.isCenterAvailable()) {
            val unavailable = LoginResp.newBuilder()
                .setCode(ErrorCode.ErrServerUnavailable)
                .setMessage("中心服暂不可用，请稍后重试")
                .build()
            if (!actor.hasState()) actor.close()
            return GamePlayerLoginAnswer.newBuilder()
                .setOk(false)
                .setResponse(unavailable)
                .setKickConnection(true)
                .build()
        }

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

        if (centerAnswer == null) {
            val unavailable = LoginResp.newBuilder()
                .setCode(ErrorCode.ErrServerUnavailable)
                .setMessage("中心服通信失败，请稍后重试")
                .build()
            if (!actor.hasState()) actor.close()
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

    suspend fun dispatchPlayerClientMsg(actor: Actor<PlayerActorId, Player>, ask: PlayerClientMsgAsk) {
        if (!actor.hasState()) return
        val handler = requestRegistry.find<Player>(ask.msgId)
        if (handler == null) {
            logger.warn { "未找到 Player 客户端处理器: playerId=${actor.state.playerId}, msgId=${ask.msgId}" }
            return
        }
        handler.dispatchPlayerRequest(actor.state, ask.body)
    }

    suspend fun handleLogoutReq(player: Player, @Suppress("UNUSED_PARAMETER") request: LogoutReq) {
        val answer = Cluster.callCenter { stub ->
            stub.logout(
                CenterLogoutAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .build(),
            )
        }
        val resp = answer?.response ?: LogoutResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("已退出登录").build()
        sessionService.postKick(player.sessionId, MsgId.MsgLogoutResp, resp, "client-logout")
    }

    suspend fun handlePlayerOffline(actor: Actor<PlayerActorId, Player>, ask: GamePlayerOfflineAsk): GamePlayerOfflineAnswer {
        if (!actor.hasState()) {
            actor.close()
            return GamePlayerOfflineAnswer.newBuilder().setOk(true).build()
        }
        val state = actor.state
        if (state.sessionId != ask.sessionId) {
            return GamePlayerOfflineAnswer.newBuilder().setOk(true).build()
        }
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
        savePlayer(state.dbPlayer)
        actor.close()
        logger.debug { "PlayerActor 已下线并保存: playerId=${state.playerId}, reason=${ask.reason}" }
        return GamePlayerOfflineAnswer.newBuilder().setOk(true).build()
    }

    private suspend fun loadOrCreatePlayer(playerId: Long, accountId: String, username: String): DbPlayer {
        val now = System.currentTimeMillis()
        if (!Db.initialized) {
            return memoryPlayers.computeIfAbsent(playerId) {
                DbPlayer(_id = playerId, accountId = accountId, username = username, createdAt = now, lastLoginAt = now)
            }
        }
        val stored = Db.dbPlayer.findOne(playerId)
        if (stored != null) {
            return stored
        }
        val created = DbPlayer(_id = playerId, accountId = accountId, username = username, createdAt = now, lastLoginAt = now)
        Db.dbPlayer.replace(created)
        logger.info { "MongoDB 创建新玩家主档: playerId=$playerId, username=$username" }
        return created
    }

    private suspend fun savePlayer(player: DbPlayer) {
        if (!Db.initialized) {
            memoryPlayers[player._id] = player
            return
        }
        Db.dbPlayer.replace(player)
    }

    override suspend fun onShutdown() {
        memoryPlayers.clear()
    }
}
