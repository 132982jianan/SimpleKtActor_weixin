package chat.common.db

import chat.common.mongo.DbDocument
import kotlinx.serialization.Serializable

/*
 功能：玩家好友与分组持久化文档（集合名：FriendProfile）。
 */
@Serializable
data class DbFriendProfile(
    // 归属玩家唯一 ID
    override val _id: Long,
    // 归属玩家用户名
    val username: String = "",
    // 好友分组名称列表（含默认分组）
    val groups: List<String> = emptyList(),
    // 好友玩家 ID 到好友条目的映射
    val playerId2FriendEntryMap: Map<Long, DbFriendEntry> = emptyMap(),
    // 收到的待审批好友申请列表
    val incomingApplies: List<DbFriendApply> = emptyList(),
    // 发出的待审批好友申请列表
    val outgoingApplies: List<DbFriendApply> = emptyList(),
) : DbDocument<Long>
