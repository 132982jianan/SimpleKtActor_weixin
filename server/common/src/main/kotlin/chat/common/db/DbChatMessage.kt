package chat.common.db

import chat.common.mongo.DbDocument
import chat.proto.ChatChannel
import chat.proto.ChatMessage
import chat.proto.ChatMessageType
import kotlinx.serialization.Serializable

/*
 功能：聊天消息持久化文档（集合名：ChatMessage），同时覆盖群聊与 1 对 1 私聊历史恢复。
 */
@Serializable
data class DbChatMessage(
    // 消息唯一 ID
    override val _id: Long,
    // 会话分区键（群聊：room:{roomId}，私聊：pm:{userA}#{userB}）
    val conversationKey: String = "",
    // 所属聊天频道枚举值
    val channel: Int = 0,
    // 消息类型枚举值（文本或系统通知）
    val messageType: Int = 0,
    // 目标群聊 ID（私聊为 0）
    val roomId: Long = 0L,
    // 发送方玩家 ID（系统消息为 0）
    val senderPlayerId: Long = 0L,
    // 发送方用户名
    val senderName: String = "",
    // 私聊目标玩家 ID（群聊为 0）
    val targetPlayerId: Long = 0L,
    // 私聊目标用户名（群聊为空）
    val targetUsername: String = "",
    // 聊天文本内容
    val content: String = "",
    // 发送时间戳（毫秒）
    val timestamp: Long = 0L,
) : DbDocument<Long> {
    /*
     功能：将持久化消息文档转换为客户端协议结构 ChatMessage。
     */
    fun toProto(): ChatMessage {
        return ChatMessage.newBuilder()
            .setMessageId(_id)
            .setChannel(ChatChannel.forNumber(channel) ?: ChatChannel.ChatChannelUnknown)
            .setMessageType(ChatMessageType.forNumber(messageType) ?: ChatMessageType.ChatMessageText)
            .setRoomId(roomId)
            .setSenderPlayerId(senderPlayerId)
            .setSenderName(senderName)
            .setTargetPlayerId(targetPlayerId)
            .setTargetUsername(targetUsername)
            .setContent(content)
            .setTimestamp(timestamp)
            .build()
    }

    companion object {
        // 群聊消息会话分区键前缀
        const val ROOM_KEY_PREFIX: String = "room:"
        // 一对一私聊消息会话分区键前缀
        const val PRIVATE_KEY_PREFIX: String = "pm:"

        /*
         功能：构造群聊消息在 MongoDB 中的会话分区键。
         */
        fun roomConversationKey(roomId: Long): String {
            return "$ROOM_KEY_PREFIX$roomId"
        }

        /*
         功能：构造一对一私聊消息在 MongoDB 中的会话分区键。
         */
        fun privateConversationKey(conversationKey: String): String {
            return "$PRIVATE_KEY_PREFIX$conversationKey"
        }

        /*
         功能：将客户端协议结构 ChatMessage 转换为持久化文档 DbChatMessage。
         */
        fun fromProto(conversationKey: String, msg: ChatMessage): DbChatMessage {
            return DbChatMessage(
                _id = msg.messageId,
                conversationKey = conversationKey,
                channel = msg.channel.number,
                messageType = msg.messageType.number,
                roomId = msg.roomId,
                senderPlayerId = msg.senderPlayerId,
                senderName = msg.senderName,
                targetPlayerId = msg.targetPlayerId,
                targetUsername = msg.targetUsername,
                content = msg.content,
                timestamp = msg.timestamp,
            )
        }
    }
}
