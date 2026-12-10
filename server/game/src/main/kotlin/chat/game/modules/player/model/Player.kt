package chat.game.modules.player.model

import chat.common.actor.ActorStateBase
import chat.common.db.DbPlayer

/**
 * PlayerActor 独占状态（对齐 SimpleKtActor Player 模型）。
 */
class Player(
    var dbPlayer: DbPlayer,
    var sessionId: Long,
) : ActorStateBase<PlayerActorId> {
    val playerId: Long get() = dbPlayer._id
    val accountId: String get() = dbPlayer.accountId
    val username: String get() = dbPlayer.username
}
