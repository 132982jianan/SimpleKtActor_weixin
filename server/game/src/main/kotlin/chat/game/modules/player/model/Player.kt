package chat.game.modules.player.model

import chat.common.actor.ActorStateBase
import chat.common.db.DbPlayer

/*
 功能：PlayerActor 独占状态（对齐 SimpleKtActor Player 模型）。
 */
class Player(
    // 持久化玩家主档文档
    var dbPlayer: DbPlayer,
    // 当前绑定的 SessionActor 会话 ID
    var sessionId: Long,
) : ActorStateBase<PlayerActorId> {
    // 玩家唯一 ID
    val playerId: Long get() = dbPlayer._id
    // 关联账号唯一 ID
    val accountId: String get() = dbPlayer.accountId
    // 玩家用户名/昵称
    val username: String get() = dbPlayer.username
}
