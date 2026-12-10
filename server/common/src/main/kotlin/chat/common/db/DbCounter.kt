package chat.common.db

import chat.common.mongo.DbDocument
import kotlinx.serialization.Serializable

/**
 * MongoDB 自增序列文档（集合名：Counter）。
 */
@Serializable
data class DbCounter(
    override val _id: String,
    val seq: Long = 0L,
) : DbDocument<String>
