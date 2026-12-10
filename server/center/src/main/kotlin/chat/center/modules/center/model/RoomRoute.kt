package chat.center.modules.center.model

import chat.common.db.DbChatRoom
import chat.common.nacos.NodeId
import chat.proto.RoomBrief
import chat.proto.RoomMemberBrief
import chat.proto.RoomRole
import chat.proto.UserBrief

/**
 * Center 维护的全局群聊路由与管理元信息：
 * - persistedMemberIds：已加入该群的全部持久化成员（重启后保留）
 * - onlineMemberIds：当前在线成员
 * - adminUserIds：群管理员 ID 集合（群主固定为 creatorUserId）
 * - notice：群公告
 * - chatNodeId：承载该群 ChatRoomActor 的房间服节点
 */
class RoomRoute(
    val roomId: Long,
    val roomName: String,
    val isLobby: Boolean,
    var chatNodeId: NodeId,
    val creatorUserId: Long,
    val creatorName: String,
    val createdAt: Long,
    var notice: String = "",
    val adminUserIds: LinkedHashSet<Long> = linkedSetOf(),
    val persistedMemberIds: LinkedHashSet<Long> = linkedSetOf(),
    val onlineMemberIds: LinkedHashSet<Long> = linkedSetOf(),
    val memberNames: MutableMap<Long, String> = linkedMapOf(),
) {
    fun roleOf(userId: Long): RoomRole =
        when {
            !isLobby && creatorUserId > 0L && userId == creatorUserId -> RoomRole.RoomRoleOwner
            adminUserIds.contains(userId) -> RoomRole.RoomRoleAdmin
            else -> RoomRole.RoomRoleMember
        }

    fun isMember(userId: Long): Boolean =
        onlineMemberIds.contains(userId) || persistedMemberIds.contains(userId)

    fun toBrief(joined: Boolean): RoomBrief {
        val count = if (isLobby) {
            onlineMemberIds.size
        } else {
            maxOf(persistedMemberIds.size, onlineMemberIds.size)
        }
        return RoomBrief.newBuilder()
            .setRoomId(roomId)
            .setRoomName(roomName)
            .setIsLobby(isLobby)
            .setMemberCount(count)
            .setJoined(joined)
            .setCreatorUserId(creatorUserId)
            .setCreatorName(creatorName)
            .setCreatedAt(createdAt)
            .setNotice(notice)
            .build()
    }

    fun toDetailedMembers(onlineUsersById: Map<Long, OnlineUser>): List<RoomMemberBrief> {
        val allIds = LinkedHashSet<Long>()
        if (isLobby) {
            allIds.addAll(onlineMemberIds)
        } else {
            allIds.addAll(persistedMemberIds)
            allIds.addAll(onlineMemberIds)
        }
        return allIds.map { uid ->
            val onlineUser = onlineUsersById[uid]
            val userBrief = onlineUser?.toBrief(online = true)
                ?: UserBrief.newBuilder()
                    .setUserId(uid)
                    .setUsername(memberNames[uid] ?: "用户$uid")
                    .setOnline(false)
                    .build()
            RoomMemberBrief.newBuilder()
                .setUser(userBrief)
                .setRole(roleOf(uid))
                .build()
        }.sortedWith(
            compareByDescending<RoomMemberBrief> { it.role.number }
                .thenByDescending { it.user.online }
                .thenBy { it.user.userId },
        )
    }

    fun toDbDoc(): DbChatRoom =
        DbChatRoom(
            _id = roomId,
            roomName = roomName,
            isLobby = isLobby,
            creatorUserId = creatorUserId,
            creatorName = creatorName,
            createdAt = createdAt,
            notice = notice,
            adminUserIds = adminUserIds.toList(),
            memberUserIds = persistedMemberIds.toList(),
            memberNames = memberNames.mapKeys { it.key.toString() },
        )
}
