package chat.common.db

import kotlinx.serialization.Serializable

/*
 功能：持久化好友申请子条目。
 */
@Serializable
data class DbFriendApply(
    // 申请人玩家 ID
    val fromPlayerId: Long = 0L,
    // 申请人用户名
    val fromUsername: String = "",
    // 被申请人玩家 ID
    val toPlayerId: Long = 0L,
    // 被申请人用户名
    val toUsername: String = "",
    // 申请附带验证留言
    val remark: String = "",
    // 申请人预先选定的好友分组名称
    val fromGroupName: String = "",
    // 申请发起时间戳（毫秒）
    val createdAt: Long = 0L,
)
