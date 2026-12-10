package chat.game.modules.account.model

import chat.common.actor.ActorStateBase
import chat.common.db.DbAccount

/**
 * AccountActor 独占状态：持有持久化账号文档、当前绑定会话与玩家 ID。
 */
class AccountActorState(
    var dbAccount: DbAccount,
    var sessionId: Long,
) : ActorStateBase<AccountActorId>
