package chat.server.modules.room.model

import chat.common.actor.ActorIdBase

/**
 * 聊天室房间 Actor 标识（每间聊天室独立一个单并发 Actor）。
 */
data class ChatRoomActorId(val roomId: Long) : ActorIdBase {
    override fun toString(): String {
        return "ChatRoom($roomId)"
    }
}
