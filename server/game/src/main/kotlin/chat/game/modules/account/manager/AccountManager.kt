package chat.game.modules.account.manager

import chat.common.actor.Actor
import chat.common.actor.ActorManagerService
import chat.common.db.DbAccount
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.modules.id.IdService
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

private val logger = KotlinLogging.logger {}

/**
 * AccountActor 生命周期与 MongoDB 账号持久化管理器（由 AccountService 对外暴露）。
 */
object AccountManager : IService {
    private val actorManagerService: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    private val playerService: PlayerService
        get() = SingletonFactory.getInst(PlayerService::class.java)

    private val sessionService: SessionService
        get() = SingletonFactory.getInst(SessionService::class.java)

    private val idService: IdService
        get() = SingletonFactory.getInst(IdService::class.java)

    /*
     功能：（Game.SessionActor -> Game.AccountActor）调用目标 AccountActor 执行账号登录与玩家拉起。
     */
    suspend fun callAccountLogin(accountId: String, ask: GameAccountLoginAsk): GameAccountLoginAnswer {
        val answer: GameAccountLoginAnswer? = actorManagerService.callProto(AccountActorId(accountId), ask)
        if (answer != null) {
            return answer
        }
        return GameAccountLoginAnswer.newBuilder()
            .setOk(false)
            .setErrorCode(ErrorCode.ErrServerUnavailable)
            .setMessage("账号服务暂不可用")
            .build()
    }

    /*
     功能：（Game.SessionActor -> Game.AccountActor）异步投递账号登出清理消息。
     */
    fun postAccountLogout(accountId: String, ask: GameAccountLogoutAsk) {
        actorManagerService.postProto(AccountActorId(accountId), ask)
    }

    /*
     功能：（Game.SessionActor -> Game.AccountActor）异步投递客户端业务上行消息。
     */
    fun postClientMsg(accountId: String, ask: GameClientMsgAsk) {
        actorManagerService.postProto(AccountActorId(accountId), ask)
    }

    /*
     功能：（Game.AccountActor -> Game.PlayerActor）加载或创建 MongoDB 账号文档并委托 PlayerActor 完成上线登记。
     */
    suspend fun handleAccountLogin(
        actor: Actor<AccountActorId, AccountActorState>,
        ask: GameAccountLoginAsk,
    ): GameAccountLoginAnswer {
        // 1. 校验登录用户名非空及长度上限，非法时及时关闭未初始化的空 Actor
        val cfg = GlobalConfigModule.global
        val loginName = ask.loginName.trim()
        if (loginName.isEmpty() || loginName.length > cfg.maxUsernameLen) {
            if (!actor.hasState()) {
                actor.close()
            }
            return GameAccountLoginAnswer.newBuilder()
                .setOk(false)
                .setErrorCode(ErrorCode.ErrInvalidParam)
                .setMessage("用户名不能为空且长度不能超过 ${cfg.maxUsernameLen} 个字符")
                .build()
        }

        // 2. 加载或创建 MongoDB 账号主档，并委托 PlayerActor 向 Center 执行上线仲裁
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

        // 3. 若玩家上线被拒（如顶号冲突或中心服异常），按策略清理在线占位与 Actor 并返回错误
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

        // 4. 上线成功后更新账号在线 Game 节点与登录时间，落库并绑定当前会话状态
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

    /*
     功能：（Game.AccountActor -> Game.PlayerActor）校验当前 sessionId 匹配后转发客户端业务消息至 PlayerActor。
     */
    fun dispatchAccountRequest(actor: Actor<AccountActorId, AccountActorState>, ask: GameClientMsgAsk) {
        // 1. 校验账号状态有效且来源 sessionId 与当前绑定会话一致，丢弃过期会话消息
        if (!actor.hasState()) {
            return
        }
        val state = actor.state
        if (state.sessionId != ask.sessionId) {
            logger.debug { "忽略过期会话上行消息: accountId=${ask.accountId}, reqSession=${ask.sessionId}, curSession=${state.sessionId}" }
            return
        }

        // 2. 将合法上行消息投递至对应 PlayerActor 邮箱执行
        playerService.postPlayerClientMsg(
            state.dbAccount.playerId,
            PlayerClientMsgAsk.newBuilder()
                .setMsgId(ask.msgId)
                .setBody(ask.body)
                .build(),
        )
    }

    /*
     功能：（Game.AccountActor -> Game.PlayerActor）清空账号在线节点字段，等待 PlayerActor 下线完成后关闭 AccountActor。
     */
    suspend fun handleAccountLogout(actor: Actor<AccountActorId, AccountActorState>, ask: GameAccountLogoutAsk) {
        // 1. 校验账号状态与 sessionId 归属，防止旧连接下线误清新连接状态
        if (!actor.hasState()) {
            actor.close()
            return
        }
        val state = actor.state
        if (state.sessionId != ask.sessionId) {
            return
        }

        // 2. 清空 MongoDB 在线节点标记，并挂起等待 PlayerActor 完成下线与主档保存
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

        // 3. 关闭当前 AccountActor 释放内存
        actor.close()
    }

    /*
     功能：从 MongoDB 加载已有账号，若不存在则通过原子计数器分配 playerId 并插入新账号文档。
     */
    private suspend fun loadOrCreateAccount(accountId: String, loginType: String, loginName: String): DbAccount {
        // 1. 优先查询 MongoDB 已有账号记录，命中则直接返回
        val now = System.currentTimeMillis()
        val existing = Db.dbAccount.findOne(accountId)
        if (existing != null) {
            return existing
        }

        // 2. 首次登录时通过原子计数器分配全局唯一 playerId 并尝试插入新账号文档
        val newPlayerId = idService.newPlayerId()
        val created = DbAccount(
            _id = accountId,
            loginType = loginType,
            loginName = loginName,
            playerId = newPlayerId,
            createdAt = now,
        )
        if (Db.dbAccount.insert(created)) {
            logger.info { "MongoDB 创建新账号: accountId=$accountId, playerId=$newPlayerId" }
            return created
        }

        // 3. 并发插入触发主键冲突时，回查并返回最终生效的账号文档
        val existingAfterConflict = Db.dbAccount.findOne(accountId)
        if (existingAfterConflict != null) {
            return existingAfterConflict
        }
        return created
    }

    /*
     功能：将账号最新状态全量持久化写入 MongoDB。
     */
    private suspend fun saveAccount(account: DbAccount) {
        Db.dbAccount.replace(account)
    }

    /*
     功能：更新 MongoDB 账号文档中的 onlineGameId 在线节点字段。
     */
    private suspend fun updateOnlineGameId(accountId: String, gameId: String?) {
        Db.dbAccount.updateField(accountId, DbAccount::onlineGameId, gameId)
    }
}
