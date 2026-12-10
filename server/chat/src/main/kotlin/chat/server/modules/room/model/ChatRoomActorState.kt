package chat.server.modules.room.model

import chat.common.actor.ActorStateBase
import chat.common.db.DbChatMessage
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.mongo.Db
import chat.proto.ChatChannel
import chat.proto.ChatMessage
import chat.proto.ChatMessageType
import chat.proto.RoomBrief
import com.mongodb.client.model.Filters
import com.mongodb.client.model.Sorts
import java.util.concurrent.atomic.AtomicLong

/**
 * 单个聊天室的独占状态（由 ChatRoomActor 单并发协程串行访问），支持 MongoDB 持久化与重启恢复。
 */
class ChatRoomActorState(
    val roomId: Long,
    val roomName: String,
    val isLobby: Boolean,
    val creatorPlayerId: Long,
    val creatorName: String,
    val createdAt: Long,
) : ActorStateBase<ChatRoomActorId> {
    val members = linkedMapOf<Long, RoomMember>()
    val history = ArrayDeque<ChatMessage>()
    val conversationKey: String = "room:$roomId"

    fun toBrief(joined: Boolean): RoomBrief =
        RoomBrief.newBuilder()
            .setRoomId(roomId)
            .setRoomName(roomName)
            .setIsLobby(isLobby)
            .setMemberCount(members.size)
            .setJoined(joined)
            .setCreatorPlayerId(creatorPlayerId)
            .setCreatorName(creatorName)
            .setCreatedAt(createdAt)
            .build()

    suspend fun loadHistoryFromDb() {
        if (!Db.initialized) return
        val limit = GlobalConfigModule.global.maxHistorySize
        val docs = Db.dbChatMessage.findSortedLimit(
            filter = Filters.eq("conversationKey", conversationKey),
            sort = Sorts.descending("timestamp", "_id"),
            limit = limit,
        )
        history.clear()
        for (doc in docs.asReversed()) {
            history.addLast(doc.toProto())
        }
    }

    suspend fun appendSystemMessage(text: String): ChatMessage {
        val msg = ChatMessage.newBuilder()
            .setMessageId(nextMessageId())
            .setChannel(ChatChannel.ChatChannelRoom)
            .setMessageType(ChatMessageType.ChatMessageSystem)
            .setRoomId(roomId)
            .setSenderPlayerId(0L)
            .setSenderName("系统")
            .setContent(text)
            .setTimestamp(System.currentTimeMillis())
            .build()
        appendBounded(msg)
        persistMessage(msg)
        return msg
    }

    suspend fun appendTextMessage(senderPlayerId: Long, senderName: String, content: String): ChatMessage {
        val msg = ChatMessage.newBuilder()
            .setMessageId(nextMessageId())
            .setChannel(ChatChannel.ChatChannelRoom)
            .setMessageType(ChatMessageType.ChatMessageText)
            .setRoomId(roomId)
            .setSenderPlayerId(senderPlayerId)
            .setSenderName(senderName)
            .setContent(content)
            .setTimestamp(System.currentTimeMillis())
            .build()
        appendBounded(msg)
        persistMessage(msg)
        return msg
    }

    private fun appendBounded(msg: ChatMessage) {
        val limit = GlobalConfigModule.global.maxHistorySize
        history.addLast(msg)
        while (history.size > limit) {
            history.removeFirst()
        }
    }

    private suspend fun nextMessageId(): Long =
        if (Db.initialized) {
            Db.dbCounter.incrementCounter("messageId", "seq", 1L)
        } else {
            fallbackMessageIdGen.getAndIncrement()
        }

    private suspend fun persistMessage(msg: ChatMessage) {
        if (!Db.initialized) return
        Db.dbChatMessage.replace(DbChatMessage.fromProto(conversationKey, msg))
    }

    companion object {
        private val fallbackMessageIdGen = AtomicLong(100_000L)
    }
}
