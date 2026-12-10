package chat.game.modules.account.manager

import chat.common.actor.Actor
import chat.common.actor.ActorManagerService
import chat.common.db.DbAccount
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.mongo.Db
import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.game.modules.account.model.AccountActorId
import chat.game.modules.account.model.AccountActorState
import chat.game.modules.player.PlayerService
import chat.game.modules.session.SessionService
import chat.proto.ErrorCode
import chat.rpc.proto.GameAccountLoginAnswer
import chat.rpc.proto.GameAccountLoginAsk
import chat.rpc.proto.GameAccountLogoutAsk
import chat.rpc.proto.GameClientMsgAsk
import chat.rpc.proto.GamePlayerLoginAsk
import chat.rpc.proto.GamePlayerOfflineAsk
import chat.rpc.proto.PlayerClientMsgAsk
import io.github.oshai.kotlinlogging.KotlinLogging
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

private val logger = KotlinLogging.logger {}

/**
 * AccountActor 生命周期与 MongoDB 账号持久化管理器（由 AccountService 对外暴露）。
 */
object AccountManager : IService {
    private val actorManager: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    private val playerService: PlayerService
        get() = SingletonFactory.getInst(PlayerService::class.java)

    private val sessionService: SessionService
        get() = SingletonFactory.getInst(SessionService::class.java)

    // 单元测试关闭 MongoDB 时的内存回退存储
    private val memoryAccounts = ConcurrentHashMap<String, DbAccount>()
    private val memoryPlayerIdGen = AtomicLong(10001L)

    suspend fun callAccountLogin(accountId: String, ask: GameAccountLoginAsk): GameAccountLoginAnswer =
        actorManager.callProto(AccountActorId(accountId), ask)
            ?: GameAccountLoginAnswer.newBuilder()
                .setOk(false)
                .setErrorCode(ErrorCode.ErrServerUnavailable)
                .setMessage("账号服务暂不可用")
                .build()

    fun postAccountLogout(accountId: String, ask: GameAccountLogoutAsk) {
        actorManager.postProto(AccountActorId(accountId), ask)
    }

    fun postClientMsg(accountId: String, ask: GameClientMsgAsk) {
        actorManager.postProto(AccountActorId(accountId), ask)
    }

    suspend fun handleAccountLogin(
        actor: Actor<AccountActorId, AccountActorState>,
        ask: GameAccountLoginAsk,
    ): GameAccountLoginAnswer {
        val cfg = GlobalConfigModule.global
        val loginName = ask.loginName.trim()
        if (loginName.isEmpty() || loginName.length > cfg.maxUsernameLen) {
            if (!actor.hasState()) actor.close()
            return GameAccountLoginAnswer.newBuilder()
                .setOk(false)
                .setErrorCode(ErrorCode.ErrInvalidParam)
                .setMessage("用户名不能为空且长度不能超过 ${cfg.maxUsernameLen} 个字符")
                .build()
        }

        val dbAccount = loadOrCreateAccount(ask.accountId, ask.loginType.name, loginName)
        val playerLoginAnswer = playerService.callPlayerLogin(
            dbAccount.playerId,
            GamePlayerLoginAsk.newBuilder()
                .setAccountId(dbAccount._id)
                .setPlayerId(dbAccount.playerId)
                .setLoginType(ask.loginType)
                .setLoginName(loginName)
                .setSessionId(ask.sessionId)
                .build(),
        )

        if (!playerLoginAnswer.ok) {
            if (playerLoginAnswer.kickConnection) {
                updateOnlineGameId(dbAccount._id, null)
                actor.close()
            } else if (!actor.hasState()) {
                actor.close()
            }
            return GameAccountLoginAnswer.newBuilder()
                .setOk(false)
                .setErrorCode(playerLoginAnswer.response.code)
                .setMessage(playerLoginAnswer.response.message)
                .setKickConnection(playerLoginAnswer.kickConnection)
                .build()
        }

        val updatedAccount = dbAccount.copy(
            onlineGameId = sessionService.gameId,
            loginAt = System.currentTimeMillis(),
        )
        saveAccount(updatedAccount)
        actor.state = AccountActorState(dbAccount = updatedAccount, sessionId = ask.sessionId)

        logger.debug {
            "AccountActor 登录绑定成功: accountId=${updatedAccount._id}, playerId=${updatedAccount.playerId}, sessionId=${ask.sessionId}"
        }
        return GameAccountLoginAnswer.newBuilder()
            .setOk(true)
            .setErrorCode(ErrorCode.ErrOk)
            .setPlayerId(updatedAccount.playerId)
            .build()
    }

    fun dispatchAccountRequest(actor: Actor<AccountActorId, AccountActorState>, ask: GameClientMsgAsk) {
        if (!actor.hasState()) return
        val state = actor.state
        if (state.sessionId != ask.sessionId) {
            logger.debug { "忽略过期会话上行消息: accountId=${ask.accountId}, reqSession=${ask.sessionId}, curSession=${state.sessionId}" }
            return
        }
        playerService.postPlayerClientMsg(
            state.dbAccount.playerId,
            PlayerClientMsgAsk.newBuilder()
                .setMsgId(ask.msgId)
                .setBody(ask.body)
                .build(),
        )
    }

    suspend fun handleAccountLogout(actor: Actor<AccountActorId, AccountActorState>, ask: GameAccountLogoutAsk) {
        if (!actor.hasState()) {
            actor.close()
            return
        }
        val state = actor.state
        if (state.sessionId != ask.sessionId) {
            return
        }
        val playerId = state.dbAccount.playerId
        updateOnlineGameId(state.dbAccount._id, null)
        playerService.callPlayerOffline(
            playerId,
            GamePlayerOfflineAsk.newBuilder()
                .setPlayerId(playerId)
                .setSessionId(ask.sessionId)
                .setReason(ask.reason)
                .setReportToCenter(ask.reportToCenter)
                .build(),
        )
        actor.close()
    }

    private suspend fun loadOrCreateAccount(accountId: String, loginType: String, loginName: String): DbAccount {
        val now = System.currentTimeMillis()
        if (!Db.initialized) {
            return memoryAccounts.computeIfAbsent(accountId) {
                DbAccount(
                    _id = accountId,
                    loginType = loginType,
                    loginName = loginName,
                    playerId = memoryPlayerIdGen.getAndIncrement(),
                    createdAt = now,
                )
            }
        }
        val existing = Db.dbAccount.findOne(accountId)
        if (existing != null) {
            return existing
        }
        val newPlayerId = 10000L + Db.dbCounter.incrementCounter("playerId", "seq", 1L)
        val created = DbAccount(
            _id = accountId,
            loginType = loginType,
            loginName = loginName,
            playerId = newPlayerId,
            createdAt = now,
        )
        return if (Db.dbAccount.insert(created)) {
            logger.info { "MongoDB 创建新账号: accountId=$accountId, playerId=$newPlayerId" }
            created
        } else {
            Db.dbAccount.findOne(accountId) ?: created
        }
    }

    private suspend fun saveAccount(account: DbAccount) {
        if (!Db.initialized) {
            memoryAccounts[account._id] = account
            return
        }
        Db.dbAccount.replace(account)
    }

    private suspend fun updateOnlineGameId(accountId: String, gameId: String?) {
        if (!Db.initialized) {
            memoryAccounts.computeIfPresent(accountId) { _, acc -> acc.copy(onlineGameId = gameId) }
            return
        }
        Db.dbAccount.updateField(accountId, DbAccount::onlineGameId, gameId)
    }

    override suspend fun onShutdown() {
        memoryAccounts.clear()
    }
}
