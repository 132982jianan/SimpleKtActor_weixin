package chat.common.db

import chat.common.mongo.DbDocument
import kotlinx.serialization.Serializable

/**
 * 聊天群组持久化文档（集合名：ChatRoom），保存群公告、群主/管理员与全体群成员。
 */
@Serializable
data class DbChatRoom(
    override val _id: Long,
    val roomName: String,
    val isLobby: Boolean,
    val creatorPlayerId: Long,
    val creatorName: String,
    val createdAt: Long,
    val notice: String = "",
    val adminPlayerIds: List<Long> = emptyList(),
    val memberPlayerIds: List<Long> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
) : DbDocument<Long>
