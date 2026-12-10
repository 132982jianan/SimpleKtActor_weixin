package chat.common.db

import chat.common.mongo.DbDocument
import kotlinx.serialization.Serializable

/**
 * 玩家主档案持久化文档（集合名：Player，对齐 SimpleKtActor DbPlayer）。
 */
@Serializable
data class DbPlayer(
    override val _id: Long,
    val accountId: String,
    val username: String,
    val createdAt: Long,
    val lastLoginAt: Long,
) : DbDocument<Long>
