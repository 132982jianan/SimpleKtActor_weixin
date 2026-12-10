package chat.common.db

import chat.common.mongo.DbDocument
import chat.proto.ChatChannel
import chat.proto.ChatMessage
import chat.proto.ChatMessageType
import kotlinx.serialization.Serializable

/**
 * 聊天消息持久化文档（集合名：ChatMessage），同时覆盖群聊与 1 对 1 私聊历史恢复。
 */
@Serializable
data class DbChatMessage(
    override val _id: Long,
    val conversationKey: String,
    val channel: Int,
    val messageType: Int,
    val roomId: Long,
    val senderId: Long,
    val senderName: String,
    val targetUserId: Long,
    val targetUsername: String,
    val content: String,
    val timestamp: Long,
) : DbDocument<Long> {
    fun toProto(): ChatMessage =
        ChatMessage.newBuilder()
            .setMessageId(_id)
            .setChannel(ChatChannel.forNumber(channel) ?: ChatChannel.ChatChannelUnknown)
            .setMessageType(ChatMessageType.forNumber(messageType) ?: ChatMessageType.ChatMessageText)
            .setRoomId(roomId)
            .setSenderId(senderId)
            .setSenderName(senderName)
            .setTargetUserId(targetUserId)
            .setTargetUsername(targetUsername)
            .setContent(content)
            .setTimestamp(timestamp)
            .build()

    companion object {
        fun fromProto(conversationKey: String, msg: ChatMessage): DbChatMessage =
            DbChatMessage(
                _id = msg.messageId,
                conversationKey = conversationKey,
                channel = msg.channel.number,
                messageType = msg.messageType.number,
                roomId = msg.roomId,
                senderId = msg.senderId,
                senderName = msg.senderName,
                targetUserId = msg.targetUserId,
                targetUsername = msg.targetUsername,
                content = msg.content,
                timestamp = msg.timestamp,
            )
    }
}
