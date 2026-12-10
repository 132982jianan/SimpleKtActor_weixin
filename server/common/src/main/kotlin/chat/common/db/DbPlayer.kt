package chat.common.db

import chat.common.mongo.DbDocument
import kotlinx.serialization.Serializable

/*
 功能：玩家主档案持久化文档（集合名：Player）。
 */
@Serializable
data class DbPlayer(
    // 玩家唯一 ID
    override val _id: Long,
    // 所属账号唯一 ID
    val accountId: String = "",
    // 玩家用户名/昵称
    val username: String = "",
    // 玩家档案创建时间戳（毫秒）
    val createdAt: Long = 0L,
    // 最近登录时间戳（毫秒）
    val lastLoginAt: Long = 0L,
) : DbDocument<Long>
