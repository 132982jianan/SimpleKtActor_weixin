package chat.common.db

import kotlinx.serialization.Serializable

@Serializable
data class DbFriendEntry(
    val friendUserId: Long,
    val friendUsername: String,
    val groupName: String,
    val addedAt: Long,
)
