package chat.game.modules.account.model

import chat.common.actor.ActorIdBase

/**
 * 账号 Actor 标识（格式：{loginType}_{loginName}）。
 */
data class AccountActorId(val accountId: String) : ActorIdBase {
    override fun toString(): String {
        return "Account($accountId)"
    }
}
