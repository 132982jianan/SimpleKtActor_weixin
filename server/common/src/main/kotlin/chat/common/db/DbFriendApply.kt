package chat.common.db

import kotlinx.serialization.Serializable

@Serializable
data class DbFriendApply(
    val fromPlayerId: Long,
    val fromUsername: String,
    val toPlayerId: Long,
    val toUsername: String,
    val remark: String,
    val fromGroupName: String,
    val createdAt: Long,
)
