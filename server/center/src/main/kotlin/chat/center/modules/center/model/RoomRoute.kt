package chat.center.modules.center.model

import chat.common.db.DbChatRoom
import chat.common.nacos.NodeId
import chat.proto.PlayerBrief
import chat.proto.RoomBrief
import chat.proto.RoomMemberBrief
import chat.proto.RoomRole

/**
 * Center 维护的全局群聊路由与管理元信息：
 * - persistedMemberIds：已加入该群的全部持久化成员（重启后保留）
 * - onlineMemberIds：当前在线成员
 * - adminPlayerIds：群管理员 ID 集合（群主固定为 creatorPlayerId）
 * - notice：群公告
 * - chatNodeId：承载该群 ChatRoomActor 的房间服节点
 */
class RoomRoute(
    val roomId: Long,
    val roomName: String,
    val isLobby: Boolean,
    var chatNodeId: NodeId,
    val creatorPlayerId: Long,
    val creatorName: String,
    val createdAt: Long,
    var notice: String = "",
    val adminPlayerIds: LinkedHashSet<Long> = linkedSetOf(),
    val persistedMemberIds: LinkedHashSet<Long> = linkedSetOf(),
    val onlineMemberIds: LinkedHashSet<Long> = linkedSetOf(),
    val memberNames: MutableMap<Long, String> = linkedMapOf(),
) {
    fun roleOf(playerId: Long): RoomRole =
        when {
            !isLobby && creatorPlayerId > 0L && playerId == creatorPlayerId -> RoomRole.RoomRoleOwner
            adminPlayerIds.contains(playerId) -> RoomRole.RoomRoleAdmin
            else -> RoomRole.RoomRoleMember
        }

    fun isMember(playerId: Long): Boolean =
        onlineMemberIds.contains(playerId) || persistedMemberIds.contains(playerId)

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
            .setCreatorPlayerId(creatorPlayerId)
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
        return allIds.map { pid ->
            val onlineUser = onlineUsersById[pid]
            val playerBrief = onlineUser?.toBrief(online = true)
                ?: PlayerBrief.newBuilder()
                    .setPlayerId(pid)
                    .setUsername(memberNames[pid] ?: "玩家$pid")
                    .setOnline(false)
                    .build()
            RoomMemberBrief.newBuilder()
                .setPlayer(playerBrief)
                .setRole(roleOf(pid))
                .build()
        }.sortedWith(
            compareByDescending<RoomMemberBrief> { it.role.number }
                .thenByDescending { it.player.online }
                .thenBy { it.player.playerId },
        )
    }

    fun toDbDoc(): DbChatRoom =
        DbChatRoom(
            _id = roomId,
            roomName = roomName,
            isLobby = isLobby,
            creatorPlayerId = creatorPlayerId,
            creatorName = creatorName,
            createdAt = createdAt,
            notice = notice,
            adminPlayerIds = adminPlayerIds.toList(),
            memberPlayerIds = persistedMemberIds.toList(),
            memberNames = memberNames.mapKeys { it.key.toString() },
        )
}
