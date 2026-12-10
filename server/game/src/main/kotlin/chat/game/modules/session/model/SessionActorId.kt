package chat.game.modules.session.model

import chat.common.actor.ActorIdBase

/**
 * Game 本地 WebSocket 会话 Actor 标识。
 */
data class SessionActorId(val sessionId: Long) : ActorIdBase {
    override fun toString(): String {
        return "Session($sessionId)"
    }
}
