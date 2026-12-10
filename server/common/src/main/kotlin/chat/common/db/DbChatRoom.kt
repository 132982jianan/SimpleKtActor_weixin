package chat.common.db

import chat.common.mongo.DbDocument
import kotlinx.serialization.Serializable

/*
 功能：聊天群组持久化文档（集合名：ChatRoom），保存群公告、群主/管理员与全体群成员。
 */
@Serializable
data class DbChatRoom(
    // 群聊唯一 ID
    override val _id: Long,
    // 群聊名称
    val roomName: String = "",
    // 是否为常驻公共大厅
    val isLobby: Boolean = false,
    // 群主/创建者玩家 ID（公共大厅为 0）
    val creatorPlayerId: Long = 0L,
    // 群主/创建者用户名
    val creatorName: String = "",
    // 群聊创建时间戳（毫秒）
    val createdAt: Long = 0L,
    // 群置顶公告内容
    val notice: String = "",
    // 群管理员玩家 ID 集合
    val adminPlayerIdSet: Set<Long> = emptySet(),
    // 已加入该群的全体成员玩家 ID 集合
    val memberPlayerIdSet: Set<Long> = emptySet(),
    // 群成员玩家 ID 到用户名的冗余展示映射
    val playerId2MemberNameMap: Map<Long, String> = emptyMap(),
) : DbDocument<Long>
