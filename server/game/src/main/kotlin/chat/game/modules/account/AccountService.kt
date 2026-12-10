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
    private val manager: AccountManager
        get() = SingletonFactory.getInst(AccountManager::class.java)

    suspend fun callAccountLogin(accountId: String, ask: GameAccountLoginAsk): GameAccountLoginAnswer =
        manager.callAccountLogin(accountId, ask)

    fun postAccountLogout(accountId: String, ask: GameAccountLogoutAsk) =
        manager.postAccountLogout(accountId, ask)

    fun postClientMsg(accountId: String, ask: GameClientMsgAsk) =
        manager.postClientMsg(accountId, ask)

    suspend fun handleAccountLogin(
        actor: Actor<AccountActorId, AccountActorState>,
        ask: GameAccountLoginAsk,
    ): GameAccountLoginAnswer = manager.handleAccountLogin(actor, ask)

    fun dispatchAccountRequest(actor: Actor<AccountActorId, AccountActorState>, ask: GameClientMsgAsk) =
        manager.dispatchAccountRequest(actor, ask)

    suspend fun handleAccountLogout(actor: Actor<AccountActorId, AccountActorState>, ask: GameAccountLogoutAsk) =
        manager.handleAccountLogout(actor, ask)
}
