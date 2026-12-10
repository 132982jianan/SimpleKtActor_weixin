package chat.server.modules.room.model

import chat.common.actor.ActorStateBase
import chat.common.constant.ChatConstants
import chat.common.db.DbChatMessage
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.modules.id.IdService
import chat.common.mongo.Db
import chat.common.service.SingletonFactory
import chat.proto.ChatChannel
import chat.proto.ChatMessage
import chat.proto.ChatMessageType
import chat.proto.RoomBrief
import com.mongodb.client.model.Filters
import com.mongodb.client.model.Sorts

/**
 * 单个聊天室的独占状态（由 ChatRoomActor 单并发协程串行访问），支持 MongoDB 持久化与重启恢复。
 */
class ChatRoomActorState(
    // 群聊唯一 ID
    val roomId: Long,
    // 群聊名称
    val roomName: String,
    // 是否为常驻公共大厅
    val isLobby: Boolean,
    // 群主/创建者玩家 ID（公共大厅为 0）
    val creatorPlayerId: Long,
    // 群主/创建者用户名
    val creatorName: String,
    // 群聊创建时间戳（毫秒）
    val createdAt: Long,
) : ActorStateBase<ChatRoomActorId> {
    private val idService: IdService
        get() = SingletonFactory.getInst(IdService::class.java)

    // 当前房间在线成员按玩家 ID 索引的映射
    val playerId2RoomMemberMap = linkedMapOf<Long, RoomMember>()
    // 房间内最近历史消息滑动窗口（上限由 GlobalConfig.maxHistorySize 控制）
    val history = ArrayDeque<ChatMessage>()
    // MongoDB 聊天消息集合对应的会话键（格式：room:{roomId}）
    val conversationKey: String = DbChatMessage.roomConversationKey(roomId)

    /*
     功能：将当前聊天室状态转换为客户端协议结构 RoomBrief。
     */
    fun toBrief(joined: Boolean): RoomBrief {
        return RoomBrief.newBuilder()
            .setRoomId(roomId)
            .setRoomName(roomName)
            .setIsLobby(isLobby)
            .setMemberCount(playerId2RoomMemberMap.size)
            .setJoined(joined)
            .setCreatorPlayerId(creatorPlayerId)
            .setCreatorName(creatorName)
            .setCreatedAt(createdAt)
            .build()
    }

    suspend fun loadHistoryFromDb() {
        // 1. 按时间倒序从 MongoDB 截取最近 maxHistorySize 条群聊记录
        val limit = GlobalConfigModule.global.maxHistorySize
        val historyMessageDocList = Db.dbChatMessage.findSortedLimit(
            filter = Filters.eq(DbChatMessage::conversationKey.name, conversationKey),
            sort = Sorts.descending(DbChatMessage::timestamp.name, DbChatMessage::_id.name),
            limit = limit,
        )

        // 2. 反转为时间正序回填至房间内存滑动窗口
        history.clear()
        for (messageDoc in historyMessageDocList.asReversed()) {
            history.addLast(messageDoc.toProto())
        }
    }

    suspend fun appendSystemMessage(text: String): ChatMessage {
        // 1. 分配全局消息 ID 并构造系统提示消息
        val msg = ChatMessage.newBuilder()
            .setMessageId(nextMessageId())
            .setChannel(ChatChannel.ChatChannelRoom)
            .setMessageType(ChatMessageType.ChatMessageSystem)
            .setRoomId(roomId)
            .setSenderPlayerId(ChatConstants.SYSTEM_PLAYER_ID)
            .setSenderName(ChatConstants.SYSTEM_SENDER_NAME)
            .setContent(text)
            .setTimestamp(System.currentTimeMillis())
            .build()

        // 2. 写入有界内存窗口并持久化至 MongoDB
        appendBounded(msg)
        persistMessage(msg)
        return msg
    }

    suspend fun appendTextMessage(senderPlayerId: Long, senderName: String, content: String): ChatMessage {
        // 1. 分配全局消息 ID 并构造玩家群聊文本消息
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

        // 2. 写入有界内存窗口并持久化至 MongoDB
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

    private suspend fun nextMessageId(): Long {
        return idService.newMessageId()
    }

    private suspend fun persistMessage(msg: ChatMessage) {
        Db.dbChatMessage.replace(DbChatMessage.fromProto(conversationKey, msg))
    }
}
