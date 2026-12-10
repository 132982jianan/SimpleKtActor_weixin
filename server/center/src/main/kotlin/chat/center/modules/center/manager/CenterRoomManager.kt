package chat.center.modules.center.manager

import chat.center.modules.center.model.CenterActorState
import chat.center.modules.center.model.RoomRoute
import chat.center.modules.center.model.SessionKey
import chat.common.config.NodeKind
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.nacos.NacosServiceDiscovery
import chat.common.rpc.Cluster
import chat.common.service.IService
import chat.proto.ChatChannel
import chat.proto.ChatMessage
import chat.proto.ChatMessageType
import chat.proto.ErrorCode
import chat.proto.MsgId
import chat.proto.RoomCreateResp
import chat.proto.RoomJoinResp
import chat.proto.RoomKickResp
import chat.proto.RoomLeaveResp
import chat.proto.RoomListResp
import chat.proto.RoomMembersResp
import chat.proto.RoomNoticePush
import chat.proto.RoomRole
import chat.proto.RoomSetRoleResp
import chat.proto.RoomUpdateNoticeResp
import chat.proto.RoomUpdatePush
import chat.rpc.proto.CenterRoomCreateAnswer
import chat.rpc.proto.CenterRoomCreateAsk
import chat.rpc.proto.CenterRoomJoinAnswer
import chat.rpc.proto.CenterRoomJoinAsk
import chat.rpc.proto.CenterRoomKickAnswer
import chat.rpc.proto.CenterRoomKickAsk
import chat.rpc.proto.CenterRoomLeaveAnswer
import chat.rpc.proto.CenterRoomLeaveAsk
import chat.rpc.proto.CenterRoomListAnswer
import chat.rpc.proto.CenterRoomListAsk
import chat.rpc.proto.CenterRoomMembersAnswer
import chat.rpc.proto.CenterRoomMembersAsk
import chat.rpc.proto.CenterRoomSetRoleAnswer
import chat.rpc.proto.CenterRoomSetRoleAsk
import chat.rpc.proto.CenterRoomUpdateNoticeAnswer
import chat.rpc.proto.CenterRoomUpdateNoticeAsk
import chat.rpc.proto.ChatCreateRoomAsk
import chat.rpc.proto.ChatJoinRoomAsk
import chat.rpc.proto.ChatLeaveRoomAsk
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * Center 全局群聊目录、群主/管理员权限、群公告、MongoDB 持久化与多 Chat 节点轮询分配管理器（由 CenterService 对外暴露）。
 */
object CenterRoomManager : IService {

    fun handleRoomList(state: CenterActorState, ask: CenterRoomListAsk): CenterRoomListAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterRoomListAnswer.newBuilder()
                .setResponse(RoomListResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        return CenterRoomListAnswer.newBuilder()
            .setResponse(
                RoomListResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .addAllRooms(state.buildSortedRoomBriefs(user)),
            )
            .build()
    }

    suspend fun handleRoomCreate(state: CenterActorState, ask: CenterRoomCreateAsk): CenterRoomCreateAnswer {
        state.ensureRestoredFromDb()
        val cfg = GlobalConfigModule.global
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterRoomCreateAnswer.newBuilder()
                .setResponse(RoomCreateResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val roomName = ask.request.roomName.trim()
        if (roomName.isEmpty() || roomName.length > cfg.maxRoomNameLen) {
            return CenterRoomCreateAnswer.newBuilder()
                .setResponse(
                    RoomCreateResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("群聊名称不能为空且长度不能超过 ${cfg.maxRoomNameLen} 个字符"),
                )
                .build()
        }

        if (state.roomNameIndex.containsKey(roomName)) {
            return CenterRoomCreateAnswer.newBuilder()
                .setResponse(
                    RoomCreateResp.newBuilder()
                        .setCode(ErrorCode.ErrRoomNameExists)
                        .setMessage("群聊「$roomName」已存在"),
                )
                .build()
        }

        val targetChatNode = NacosServiceDiscovery.chooseRoundRobin(NodeKind.chat)
            ?: return CenterRoomCreateAnswer.newBuilder()
                .setResponse(
                    RoomCreateResp.newBuilder()
                        .setCode(ErrorCode.ErrServerUnavailable)
                        .setMessage("暂无可用聊天房间服"),
                )
                .build()

        val roomId = state.allocateRoomId()
        val answer = Cluster.callChat(targetChatNode.nodeId) { stub ->
            stub.createRoom(
                ChatCreateRoomAsk.newBuilder()
                    .setRoomId(roomId)
                    .setRoomName(roomName)
                    .setIsLobby(false)
                    .setCreator(user.toMemberRef())
                    .build(),
            )
        }
        if (answer == null || answer.code != ErrorCode.ErrOk) {
            return CenterRoomCreateAnswer.newBuilder()
                .setResponse(
                    RoomCreateResp.newBuilder()
                        .setCode(ErrorCode.ErrServerUnavailable)
                        .setMessage("在房间服 ${targetChatNode.processName} 创建群聊失败"),
                )
                .build()
        }

        val route = RoomRoute(
            roomId = roomId,
            roomName = roomName,
            isLobby = false,
            chatNodeId = targetChatNode.nodeId,
            creatorPlayerId = user.playerId,
            creatorName = user.username,
            createdAt = System.currentTimeMillis(),
            persistedMemberIds = linkedSetOf(user.playerId),
            onlineMemberIds = linkedSetOf(user.playerId),
            memberNames = linkedMapOf(user.playerId to user.username),
        )
        user.joinedRoomIds.add(roomId)
        state.rooms[roomId] = route
        state.roomNameIndex[roomName] = roomId
        state.persistRoom(route)

        val updatePush = RoomUpdatePush.newBuilder()
            .setRoom(route.toBrief(joined = false))
            .setDeleted(false)
            .build()
        state.broadcastToUsers(state.onlineUsersById.values.filter { it.playerId != user.playerId }, MsgId.MsgRoomUpdatePush, updatePush)

        logger.info {
            "Center 创建并持久化群聊完成: roomId=$roomId, roomName=$roomName, chatNode=${targetChatNode.processName}, creator=${user.username}"
        }
        return CenterRoomCreateAnswer.newBuilder()
            .setResponse(
                RoomCreateResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("群聊创建成功")
                    .setRoom(route.toBrief(joined = true))
                    .addAllMembers(answer.membersList)
                    .addAllHistory(answer.historyList)
                    .addAllDetailedMembers(route.toDetailedMembers(state.onlineUsersById)),
            )
            .build()
    }

    suspend fun handleRoomJoin(state: CenterActorState, ask: CenterRoomJoinAsk): CenterRoomJoinAnswer {
        state.ensureRestoredFromDb()
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterRoomJoinAnswer.newBuilder()
                .setResponse(RoomJoinResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val route = state.rooms[ask.request.roomId]
            ?: return CenterRoomJoinAnswer.newBuilder()
                .setResponse(RoomJoinResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("目标群聊不存在"))
                .build()

        if (!state.ensureRoomMounted(route)) {
            return CenterRoomJoinAnswer.newBuilder()
                .setResponse(RoomJoinResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("房间服暂不可用"))
                .build()
        }

        val joinAnswer = Cluster.callChat(route.chatNodeId) { stub ->
            stub.joinRoom(
                ChatJoinRoomAsk.newBuilder()
                    .setRoomId(route.roomId)
                    .setMember(user.toMemberRef())
                    .build(),
            )
        }
        if (joinAnswer == null || joinAnswer.code != ErrorCode.ErrOk) {
            return CenterRoomJoinAnswer.newBuilder()
                .setResponse(
                    RoomJoinResp.newBuilder()
                        .setCode(joinAnswer?.code ?: ErrorCode.ErrServerUnavailable)
                        .setMessage(joinAnswer?.message ?: "加入群聊失败"),
                )
                .build()
        }

        val newlyJoined = route.onlineMemberIds.add(user.playerId)
        val membershipAdded = route.persistedMemberIds.add(user.playerId)
        route.memberNames[user.playerId] = user.username
        user.joinedRoomIds.add(route.roomId)
        if (membershipAdded) {
            state.persistRoom(route)
        }

        if (newlyJoined) {
            val updatePush = RoomUpdatePush.newBuilder()
                .setRoom(route.toBrief(joined = false))
                .setDeleted(false)
                .build()
            state.broadcastToUsers(state.onlineUsersById.values.filter { it.playerId != user.playerId }, MsgId.MsgRoomUpdatePush, updatePush)
        }

        return CenterRoomJoinAnswer.newBuilder()
            .setResponse(
                RoomJoinResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("已加入群聊")
                    .setRoom(route.toBrief(joined = true))
                    .addAllMembers(joinAnswer.membersList)
                    .addAllHistory(joinAnswer.historyList)
                    .addAllDetailedMembers(route.toDetailedMembers(state.onlineUsersById)),
            )
            .build()
    }

    suspend fun handleRoomLeave(state: CenterActorState, ask: CenterRoomLeaveAsk): CenterRoomLeaveAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterRoomLeaveAnswer.newBuilder()
                .setResponse(RoomLeaveResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val route = state.rooms[ask.request.roomId]
            ?: return CenterRoomLeaveAnswer.newBuilder()
                .setResponse(RoomLeaveResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("群聊不存在"))
                .build()

        if (route.isLobby) {
            return CenterRoomLeaveAnswer.newBuilder()
                .setResponse(
                    RoomLeaveResp.newBuilder()
                        .setCode(ErrorCode.ErrRoomCannotLeaveLobby)
                        .setMessage("不能退出常驻公共大厅")
                        .setRoomId(route.roomId),
                )
                .build()
        }

        if (!route.isMember(user.playerId)) {
            return CenterRoomLeaveAnswer.newBuilder()
                .setResponse(
                    RoomLeaveResp.newBuilder()
                        .setCode(ErrorCode.ErrNotInRoom)
                        .setMessage("您尚未加入该群聊")
                        .setRoomId(route.roomId),
                )
                .build()
        }

        state.leaveRoomRoute(user, route, playerStillOnline = true, removeMembership = true)
        return CenterRoomLeaveAnswer.newBuilder()
            .setResponse(
                RoomLeaveResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("已退出群聊")
                    .setRoomId(route.roomId),
            )
            .build()
    }

    suspend fun handleRoomMembers(state: CenterActorState, ask: CenterRoomMembersAsk): CenterRoomMembersAnswer {
        state.ensureRestoredFromDb()
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterRoomMembersAnswer.newBuilder()
                .setResponse(RoomMembersResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val route = state.rooms[ask.request.roomId]
            ?: return CenterRoomMembersAnswer.newBuilder()
                .setResponse(RoomMembersResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("群聊不存在"))
                .build()

        return CenterRoomMembersAnswer.newBuilder()
            .setResponse(
                RoomMembersResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setRoom(route.toBrief(joined = route.isMember(user.playerId)))
                    .addAllMembers(route.toDetailedMembers(state.onlineUsersById)),
            )
            .build()
    }

    suspend fun handleRoomSetRole(state: CenterActorState, ask: CenterRoomSetRoleAsk): CenterRoomSetRoleAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterRoomSetRoleAnswer.newBuilder()
                .setResponse(RoomSetRoleResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val route = state.rooms[ask.request.roomId]
            ?: return CenterRoomSetRoleAnswer.newBuilder()
                .setResponse(RoomSetRoleResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("群聊不存在"))
                .build()

        if (route.isLobby || route.roleOf(user.playerId) != RoomRole.RoomRoleOwner) {
            return CenterRoomSetRoleAnswer.newBuilder()
                .setResponse(RoomSetRoleResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("仅群主可以任命或撤销管理员"))
                .build()
        }

        val targetId = ask.request.targetPlayerId
        if (targetId == user.playerId || !route.isMember(targetId)) {
            return CenterRoomSetRoleAnswer.newBuilder()
                .setResponse(RoomSetRoleResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("目标群成员无效"))
                .build()
        }

        val targetRole = ask.request.role
        if (targetRole != RoomRole.RoomRoleAdmin && targetRole != RoomRole.RoomRoleMember) {
            return CenterRoomSetRoleAnswer.newBuilder()
                .setResponse(RoomSetRoleResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("只能设置为管理员或普通成员"))
                .build()
        }

        if (targetRole == RoomRole.RoomRoleAdmin) {
            route.adminPlayerIds.add(targetId)
        } else {
            route.adminPlayerIds.remove(targetId)
        }
        state.persistRoom(route)

        val targetName = state.onlineUsersById[targetId]?.username ?: route.memberNames[targetId] ?: "玩家$targetId"
        val actionDesc = if (targetRole == RoomRole.RoomRoleAdmin) "设为管理员" else "取消了管理员身份"
        val sysMsg = buildRoomSystemMsg(state, route.roomId, "群主「${user.username}」将「$targetName」$actionDesc")
        val detailedMembers = route.toDetailedMembers(state.onlineUsersById)

        val noticePush = RoomNoticePush.newBuilder()
            .setRoomId(route.roomId)
            .setNotice(route.notice)
            .setOperatorName(user.username)
            .setKickedSelf(false)
            .addAllMembers(detailedMembers)
            .setSystemMessage(sysMsg)
            .build()
        val roomOnlineUsers = route.onlineMemberIds.mapNotNull { state.onlineUsersById[it] }
        state.broadcastToUsers(roomOnlineUsers, MsgId.MsgRoomNoticePush, noticePush)

        return CenterRoomSetRoleAnswer.newBuilder()
            .setResponse(
                RoomSetRoleResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("群角色更新成功")
                    .setRoomId(route.roomId)
                    .addAllMembers(detailedMembers),
            )
            .build()
    }

    suspend fun handleRoomKick(state: CenterActorState, ask: CenterRoomKickAsk): CenterRoomKickAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterRoomKickAnswer.newBuilder()
                .setResponse(RoomKickResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val route = state.rooms[ask.request.roomId]
            ?: return CenterRoomKickAnswer.newBuilder()
                .setResponse(RoomKickResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("群聊不存在"))
                .build()

        if (route.isLobby) {
            return CenterRoomKickAnswer.newBuilder()
                .setResponse(RoomKickResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("不能从常驻公共大厅踢人"))
                .build()
        }

        val targetId = ask.request.targetPlayerId
        if (targetId == user.playerId || !route.isMember(targetId)) {
            return CenterRoomKickAnswer.newBuilder()
                .setResponse(RoomKickResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("目标群成员无效"))
                .build()
        }

        val operatorRole = route.roleOf(user.playerId)
        val targetRole = route.roleOf(targetId)
        if (operatorRole == RoomRole.RoomRoleMember || operatorRole.number <= targetRole.number) {
            return CenterRoomKickAnswer.newBuilder()
                .setResponse(RoomKickResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("权限不足，无法移出该群成员"))
                .build()
        }

        val targetOnline = state.onlineUsersById[targetId]
        val targetName = targetOnline?.username ?: route.memberNames[targetId] ?: "玩家$targetId"

        route.onlineMemberIds.remove(targetId)
        route.persistedMemberIds.remove(targetId)
        route.adminPlayerIds.remove(targetId)
        route.memberNames.remove(targetId)
        state.persistRoom(route)

        if (targetOnline != null) {
            targetOnline.joinedRoomIds.remove(route.roomId)
            Cluster.callChat(route.chatNodeId) { stub ->
                stub.leaveRoom(
                    ChatLeaveRoomAsk.newBuilder()
                        .setRoomId(route.roomId)
                        .setPlayerId(targetId)
                        .setUsername(targetName)
                        .setPlayerStillOnline(true)
                        .build(),
                )
            }
        }

        val sysMsg = buildRoomSystemMsg(state, route.roomId, "「$targetName」已被「${user.username}」移出群聊")
        val detailedMembers = route.toDetailedMembers(state.onlineUsersById)

        if (targetOnline != null) {
            val kickedPush = RoomNoticePush.newBuilder()
                .setRoomId(route.roomId)
                .setNotice(route.notice)
                .setOperatorName(user.username)
                .setKickedSelf(true)
                .setSystemMessage(sysMsg)
                .build()
            state.broadcastToUsers(listOf(targetOnline), MsgId.MsgRoomNoticePush, kickedPush)
        }

        val remainingPush = RoomNoticePush.newBuilder()
            .setRoomId(route.roomId)
            .setNotice(route.notice)
            .setOperatorName(user.username)
            .setKickedSelf(false)
            .addAllMembers(detailedMembers)
            .setSystemMessage(sysMsg)
            .build()
        val roomOnlineUsers = route.onlineMemberIds.mapNotNull { state.onlineUsersById[it] }
        state.broadcastToUsers(roomOnlineUsers, MsgId.MsgRoomNoticePush, remainingPush)

        val updatePush = RoomUpdatePush.newBuilder()
            .setRoom(route.toBrief(joined = false))
            .setDeleted(false)
            .build()
        state.broadcastToUsers(state.onlineUsersById.values, MsgId.MsgRoomUpdatePush, updatePush)

        return CenterRoomKickAnswer.newBuilder()
            .setResponse(
                RoomKickResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("已将「$targetName」移出群聊")
                    .setRoomId(route.roomId)
                    .addAllMembers(detailedMembers),
            )
            .build()
    }

    suspend fun handleRoomUpdateNotice(
        state: CenterActorState,
        ask: CenterRoomUpdateNoticeAsk,
    ): CenterRoomUpdateNoticeAnswer {
        val cfg = GlobalConfigModule.global
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterRoomUpdateNoticeAnswer.newBuilder()
                .setResponse(RoomUpdateNoticeResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val route = state.rooms[ask.request.roomId]
            ?: return CenterRoomUpdateNoticeAnswer.newBuilder()
                .setResponse(RoomUpdateNoticeResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("群聊不存在"))
                .build()

        val role = route.roleOf(user.playerId)
        if (route.isLobby || (role != RoomRole.RoomRoleOwner && role != RoomRole.RoomRoleAdmin)) {
            return CenterRoomUpdateNoticeAnswer.newBuilder()
                .setResponse(RoomUpdateNoticeResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("仅群主或管理员可以发布群公告"))
                .build()
        }

        val notice = ask.request.notice.trim()
        if (notice.length > cfg.maxNoticeLen) {
            return CenterRoomUpdateNoticeAnswer.newBuilder()
                .setResponse(
                    RoomUpdateNoticeResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("群公告长度不能超过 ${cfg.maxNoticeLen} 个字符"),
                )
                .build()
        }

        route.notice = notice
        state.persistRoom(route)

        val contentText = if (notice.isEmpty()) {
            "「${user.username}」清空了群公告"
        } else {
            "「${user.username}」发布了群公告：$notice"
        }
        val sysMsg = buildRoomSystemMsg(state, route.roomId, contentText)
        val detailedMembers = route.toDetailedMembers(state.onlineUsersById)

        val noticePush = RoomNoticePush.newBuilder()
            .setRoomId(route.roomId)
            .setNotice(route.notice)
            .setOperatorName(user.username)
            .setKickedSelf(false)
            .addAllMembers(detailedMembers)
            .setSystemMessage(sysMsg)
            .build()
        val roomOnlineUsers = route.onlineMemberIds.mapNotNull { state.onlineUsersById[it] }
        state.broadcastToUsers(roomOnlineUsers, MsgId.MsgRoomNoticePush, noticePush)

        val updatePush = RoomUpdatePush.newBuilder()
            .setRoom(route.toBrief(joined = false))
            .setDeleted(false)
            .build()
        state.broadcastToUsers(state.onlineUsersById.values, MsgId.MsgRoomUpdatePush, updatePush)

        return CenterRoomUpdateNoticeAnswer.newBuilder()
            .setResponse(
                RoomUpdateNoticeResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("群公告已更新")
                    .setRoom(route.toBrief(joined = true)),
            )
            .build()
    }

    private suspend fun buildRoomSystemMsg(state: CenterActorState, roomId: Long, content: String): ChatMessage =
        ChatMessage.newBuilder()
            .setMessageId(state.allocatePrivateMessageId())
            .setChannel(ChatChannel.ChatChannelRoom)
            .setMessageType(ChatMessageType.ChatMessageSystem)
            .setRoomId(roomId)
            .setSenderPlayerId(0L)
            .setSenderName("系统")
            .setContent(content)
            .setTimestamp(System.currentTimeMillis())
            .build()
}
