package chat.common.db

import chat.common.mongo.DbDocument
import kotlinx.serialization.Serializable

/**
 * 玩家好友与分组持久化文档（集合名：FriendProfile）。
 */
@Serializable
data class DbFriendProfile(
    override val _id: Long,
    val username: String,
    val groups: List<String> = emptyList(),
    val friends: Map<String, DbFriendEntry> = emptyMap(),
    val incomingApplies: List<DbFriendApply> = emptyList(),
    val outgoingApplies: List<DbFriendApply> = emptyList(),
) : DbDocument<Long>
