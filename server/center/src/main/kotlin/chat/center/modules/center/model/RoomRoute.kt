package chat.center.modules.center.model

import chat.common.db.DbChatRoom
import chat.common.nacos.NodeId
import chat.proto.PlayerBrief
import chat.proto.RoomBrief
import chat.proto.RoomMemberBrief
import chat.proto.RoomRole

/**
 * Center 维护的全局群聊路由与管理元信息：
 * - persistedMemberIdSet：已加入该群的全部持久化成员（重启后保留）
 * - onlineMemberIdSet：当前在线成员
 * - adminPlayerIdSet：群管理员 ID 集合（群主固定为 creatorPlayerId）
 * - notice：群公告
 * - chatNodeId：承载该群 ChatRoomActor 的房间服节点
 */
class RoomRoute(
    // 群聊唯一 ID
    val roomId: Long,
    // 群聊名称
    val roomName: String,
    // 是否为常驻公共大厅
    val isLobby: Boolean,
    // 当前承载该群 ChatRoomActor 的房间服节点 ID
    var chatNodeId: NodeId,
    // 群主/创建者玩家 ID（公共大厅为 0）
    val creatorPlayerId: Long,
    // 群主/创建者用户名
    val creatorName: String,
    // 群聊创建时间戳（毫秒）
    val createdAt: Long,
    // 群置顶公告内容
    var notice: String = "",
    // 群管理员玩家 ID 集合
    val adminPlayerIdSet: LinkedHashSet<Long> = linkedSetOf(),
    // 已加入该群的全部持久化成员 ID 集合
    val persistedMemberIdSet: LinkedHashSet<Long> = linkedSetOf(),
    // 当前在线成员玩家 ID 集合
    val onlineMemberIdSet: LinkedHashSet<Long> = linkedSetOf(),
    // 群成员玩家 ID 到用户名的缓存映射
    val playerId2MemberNameMap: MutableMap<Long, String> = linkedMapOf(),
) {
    /*
     功能：计算指定玩家在当前群聊内的职级（群主、管理员或普通成员）。
     */
    fun roleOf(playerId: Long): RoomRole {
        return when {
            !isLobby && creatorPlayerId > 0L && playerId == creatorPlayerId -> RoomRole.RoomRoleOwner
            adminPlayerIdSet.contains(playerId) -> RoomRole.RoomRoleAdmin
            else -> RoomRole.RoomRoleMember
        }
    }

    /*
     功能：判断指定玩家是否为本群聊成员（含在线或持久化成员）。
     */
    fun isMember(playerId: Long): Boolean {
        return onlineMemberIdSet.contains(playerId) || persistedMemberIdSet.contains(playerId)
    }

    /*
     功能：将群聊路由元信息转换为客户端协议结构 RoomBrief。
     */
    fun toBrief(joined: Boolean): RoomBrief {
        val count = if (isLobby) {
            onlineMemberIdSet.size
        } else {
            maxOf(persistedMemberIdSet.size, onlineMemberIdSet.size)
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

    /*
     功能：组装包含职级与实时在线态的群成员列表（按职级降序、在线优先、玩家 ID 升序排列）。
     */
    fun toDetailedMembers(playerId2OnlinePlayerMap: Map<Long, OnlinePlayer>): List<RoomMemberBrief> {
        // 1. 汇总目标群聊成员 ID 集合（大厅仅含在线成员，自定义群合并持久化与在线成员）
        val allPlayerIdSet = LinkedHashSet<Long>()
        if (isLobby) {
            allPlayerIdSet.addAll(onlineMemberIdSet)
        } else {
            allPlayerIdSet.addAll(persistedMemberIdSet)
            allPlayerIdSet.addAll(onlineMemberIdSet)
        }

        // 2. 结合在线状态与群内职级组装成员信息，按职级降序、在线优先、玩家 ID 升序排列
        return allPlayerIdSet.map { pid ->
            val onlinePlayer = playerId2OnlinePlayerMap[pid]
            val playerBrief = onlinePlayer?.toBrief(online = true)
                ?: PlayerBrief.newBuilder()
                    .setPlayerId(pid)
                    .setUsername(playerId2MemberNameMap[pid] ?: "玩家$pid")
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

    /*
     功能：将群聊路由元信息转换为 MongoDB 持久化文档 DbChatRoom。
     */
    fun toDbDoc(): DbChatRoom {
        return DbChatRoom(
            _id = roomId,
            roomName = roomName,
            isLobby = isLobby,
            creatorPlayerId = creatorPlayerId,
            creatorName = creatorName,
            createdAt = createdAt,
            notice = notice,
            adminPlayerIdSet = LinkedHashSet(adminPlayerIdSet),
            memberPlayerIdSet = LinkedHashSet(persistedMemberIdSet),
            playerId2MemberNameMap = LinkedHashMap(playerId2MemberNameMap),
        )
    }
}
