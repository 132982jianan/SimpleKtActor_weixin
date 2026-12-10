package chat.common.db

import chat.common.mongo.DbDocument
import kotlinx.serialization.Serializable

/*
 功能：账号持久化文档（集合名：Account，主键格式："{loginType}_{loginName}"）。
 */
@Serializable
data class DbAccount(
    // 账号唯一主键（{loginType}_{loginName}）
    override val _id: String,
    // 登录方式名称
    val loginType: String = "",
    // 玩家原始登录名
    val loginName: String = "",
    // 关联的玩家唯一 ID
    val playerId: Long = 0L,
    // 当前在线所在的 Game 节点标识（离线为 null）
    val onlineGameId: String? = null,
    // 最近一次登录时间戳（毫秒）
    val loginAt: Long? = null,
    // 账号创建时间戳（毫秒）
    val createdAt: Long = 0L,
) : DbDocument<String>
