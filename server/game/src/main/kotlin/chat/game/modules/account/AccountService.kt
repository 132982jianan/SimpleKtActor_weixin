package chat.game.modules.account

import chat.common.actor.Actor
import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.game.modules.account.manager.AccountManager
import chat.game.modules.account.model.AccountActorId
import chat.game.modules.account.model.AccountActorState
import chat.rpc.proto.GameAccountLoginAnswer
import chat.rpc.proto.GameAccountLoginAsk
import chat.rpc.proto.GameAccountLogoutAsk
import chat.rpc.proto.GameClientMsgAsk

/**
 * Account 领域服务对外唯一入口（SingletonFactory 注入 AccountManager）。
 */
object AccountService : IService {
    private val accountManager: AccountManager
        get() = SingletonFactory.getInst(AccountManager::class.java)

    /*
     功能：（Game.SessionActor -> Game.AccountActor）挂起调用账号登录校验与玩家拉起流程。
     */
    suspend fun callAccountLogin(accountId: String, ask: GameAccountLoginAsk): GameAccountLoginAnswer {
        return accountManager.callAccountLogin(accountId, ask)
    }

    /*
     功能：（Game.SessionActor -> Game.AccountActor）异步投递账号登出或断连清理消息。
     */
    fun postAccountLogout(accountId: String, ask: GameAccountLogoutAsk) {
        accountManager.postAccountLogout(accountId, ask)
    }

    /*
     功能：（Game.SessionActor -> Game.AccountActor）异步投递已登录客户端业务上行消息。
     */
    fun postClientMsg(accountId: String, ask: GameClientMsgAsk) {
        accountManager.postClientMsg(accountId, ask)
    }

    /*
     功能：（Game.AccountActor 内部执行）校验并加载账号主档，继而调用 PlayerActor 完成上线。
     */
    suspend fun handleAccountLogin(
        actor: Actor<AccountActorId, AccountActorState>,
        ask: GameAccountLoginAsk,
    ): GameAccountLoginAnswer {
        return accountManager.handleAccountLogin(actor, ask)
    }

    /*
     功能：（Game.AccountActor -> Game.PlayerActor）校验会话归属并将业务消息转发至 PlayerActor。
     */
    fun dispatchAccountRequest(actor: Actor<AccountActorId, AccountActorState>, ask: GameClientMsgAsk) {
        accountManager.dispatchAccountRequest(actor, ask)
    }

    /*
     功能：（Game.AccountActor -> Game.PlayerActor）释放账号在线占位并通知 PlayerActor 执行下线清理。
     */
    suspend fun handleAccountLogout(actor: Actor<AccountActorId, AccountActorState>, ask: GameAccountLogoutAsk) {
        accountManager.handleAccountLogout(actor, ask)
    }
}
