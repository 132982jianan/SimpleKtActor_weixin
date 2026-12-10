package chat.game.modules.player.model

import chat.common.actor.ActorIdBase

/**
 * 玩家 Actor 标识（由 MongoDB 持久化分配的唯一 playerId）。
 */
data class PlayerActorId(val playerId: Long) : ActorIdBase {
    override fun toString(): String {
        return "Player($playerId)"
    }
}
