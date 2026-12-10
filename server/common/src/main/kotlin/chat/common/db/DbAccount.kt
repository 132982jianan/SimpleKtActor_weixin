package chat.common.db

import chat.common.mongo.DbDocument
import kotlinx.serialization.Serializable

/**
 * 账号持久化文档（集合名：Account，主键格式："{loginType}_{loginName}"，对齐 SimpleKtActor DbAccount）。
 */
@Serializable
data class DbAccount(
    override val _id: String,
    val loginType: String,
    val loginName: String,
    val playerId: Long,
    val onlineGameId: String? = null,
    val loginAt: Long? = null,
    val createdAt: Long,
) : DbDocument<String>
