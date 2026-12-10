package chat.game.modules.account.model

import chat.common.actor.ActorStateBase
import chat.common.db.DbAccount

/*
 功能：AccountActor 独占状态，持有持久化账号文档与当前绑定会话 ID。
 */
class AccountActorState(
    // 持久化账号主档文档
    var dbAccount: DbAccount,
    // 当前绑定的 SessionActor 会话 ID
    var sessionId: Long,
) : ActorStateBase<AccountActorId>
