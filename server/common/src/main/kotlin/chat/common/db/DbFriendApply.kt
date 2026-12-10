package chat.common.db

import kotlinx.serialization.Serializable

@Serializable
data class DbFriendApply(
    val applyId: String,
    val fromUserId: Long,
    val fromUsername: String,
    val toUserId: Long,
    val toUsername: String,
    val remark: String,
    val fromGroupName: String,
    val createdAt: Long,
)
