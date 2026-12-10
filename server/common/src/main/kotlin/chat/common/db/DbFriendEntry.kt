package chat.common.db

import kotlinx.serialization.Serializable

/*
 功能：持久化好友关系子条目。
 */
@Serializable
data class DbFriendEntry(
    // 好友玩家唯一 ID
    val friendPlayerId: Long = 0L,
    // 好友用户名
    val friendUsername: String = "",
    // 所属好友分组名称
    val groupName: String = "",
    // 成为好友的时间戳（毫秒）
    val addedAt: Long = 0L,
)
