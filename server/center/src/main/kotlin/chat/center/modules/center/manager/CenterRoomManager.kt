package chat.center.modules.center.manager

import chat.center.modules.center.model.CenterActorState
import chat.center.modules.center.model.RoomRoute
import chat.center.modules.center.model.SessionKey
import chat.common.config.NodeKind
import chat.common.constant.ChatConstants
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

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）查询全服群聊目录列表（按大厅优先与 roomId 排序）。
     */
    fun handleRoomList(state: CenterActorState, ask: CenterRoomListAsk): CenterRoomListAnswer {
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterRoomListAnswer.newBuilder()
                .setResponse(RoomListResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }
        return CenterRoomListAnswer.newBuilder()
            .setResponse(
                RoomListResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .addAllRooms(state.buildSortedRoomBriefs(onlinePlayer)),
            )
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor -> Chat.ChatRoomActor）创建持久化自定义群聊并轮询分配至健康 Chat 节点。
     */
    suspend fun handleRoomCreate(state: CenterActorState, ask: CenterRoomCreateAsk): CenterRoomCreateAnswer {
        // 1. 确保群聊目录已从 MongoDB 恢复，并校验玩家登录态、群名称长度与重名约束
        state.ensureRestoredFromDb()
        val globalConfig = GlobalConfigModule.global
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterRoomCreateAnswer.newBuilder()
                .setResponse(RoomCreateResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val roomName = ask.request.roomName.trim()
        if (roomName.isEmpty() || roomName.length > globalConfig.maxRoomNameLen) {
            return CenterRoomCreateAnswer.newBuilder()
                .setResponse(
                    RoomCreateResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("群聊名称不能为空且长度不能超过 ${globalConfig.maxRoomNameLen} 个字符"),
                )
                .build()
        }

        if (state.roomName2RoomIdMap.containsKey(roomName)) {
            return CenterRoomCreateAnswer.newBuilder()
                .setResponse(
                    RoomCreateResp.newBuilder()
                        .setCode(ErrorCode.ErrRoomNameExists)
                        .setMessage("群聊「$roomName」已存在"),
                )
                .build()
        }

        // 2. 轮询选取一个健康 Chat 节点，分配全局唯一 roomId 并在该节点初始化 ChatRoomActor
        val targetChatNode = NacosServiceDiscovery.chooseRoundRobin(NodeKind.chat)
        if (targetChatNode == null) {
            return CenterRoomCreateAnswer.newBuilder()
                .setResponse(
                    RoomCreateResp.newBuilder()
                        .setCode(ErrorCode.ErrServerUnavailable)
                        .setMessage("暂无可用聊天房间服"),
                )
                .build()
        }

        val roomId = state.allocateRoomId()
        val chatCreateRoomAnswer = Cluster.callChat(targetChatNode.nodeId) { stub ->
            stub.createRoom(
                ChatCreateRoomAsk.newBuilder()
                    .setRoomId(roomId)
                    .setRoomName(roomName)
                    .setIsLobby(false)
                    .setCreator(onlinePlayer.toMemberRef())
                    .build(),
            )
        }
        if (chatCreateRoomAnswer == null || chatCreateRoomAnswer.code != ErrorCode.ErrOk) {
            return CenterRoomCreateAnswer.newBuilder()
                .setResponse(
                    RoomCreateResp.newBuilder()
                        .setCode(ErrorCode.ErrServerUnavailable)
                        .setMessage("在房间服 ${targetChatNode.processName} 创建群聊失败"),
                )
                .build()
        }

        // 3. 构建 RoomRoute 注册到 Center 内存目录，将创建者记为群主并持久化至 MongoDB
        val roomRoute = RoomRoute(
            roomId = roomId,
            roomName = roomName,
            isLobby = false,
            chatNodeId = targetChatNode.nodeId,
            creatorPlayerId = onlinePlayer.playerId,
            creatorName = onlinePlayer.username,
            createdAt = System.currentTimeMillis(),
            persistedMemberIdSet = linkedSetOf(onlinePlayer.playerId),
            onlineMemberIdSet = linkedSetOf(onlinePlayer.playerId),
            playerId2MemberNameMap = linkedMapOf(onlinePlayer.playerId to onlinePlayer.username),
        )
        onlinePlayer.joinedRoomIdSet.add(roomId)
        state.roomId2RoomRouteMap[roomId] = roomRoute
        state.roomName2RoomIdMap[roomName] = roomId
        state.persistRoom(roomRoute)

        // 4. 向其余全服在线玩家广播新群创建通知，并返回完整建群结果给创建者
        val roomUpdatePush = RoomUpdatePush.newBuilder()
            .setRoom(roomRoute.toBrief(joined = false))
            .setDeleted(false)
            .build()
        val otherOnlinePlayers = state.playerId2OnlinePlayerMap.values.filter { it.playerId != onlinePlayer.playerId }
        state.broadcastToPlayers(otherOnlinePlayers, MsgId.MsgRoomUpdatePush, roomUpdatePush)

        logger.info {
            "Center 创建并持久化群聊完成: roomId=$roomId, roomName=$roomName, chatNode=${targetChatNode.processName}, creator=${onlinePlayer.username}"
        }
        return CenterRoomCreateAnswer.newBuilder()
            .setResponse(
                RoomCreateResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("群聊创建成功")
                    .setRoom(roomRoute.toBrief(joined = true))
                    .addAllMembers(chatCreateRoomAnswer.membersList)
                    .addAllHistory(chatCreateRoomAnswer.historyList)
                    .addAllDetailedMembers(roomRoute.toDetailedMembers(state.playerId2OnlinePlayerMap)),
            )
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor -> Chat.ChatRoomActor）玩家加入目标群聊并持久化成员关系，返回成员与历史消息。
     */
    suspend fun handleRoomJoin(state: CenterActorState, ask: CenterRoomJoinAsk): CenterRoomJoinAnswer {
        // 1. 校验登录态、目标群聊存在性并解析健康的承载 Chat 节点
        state.ensureRestoredFromDb()
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterRoomJoinAnswer.newBuilder()
                .setResponse(RoomJoinResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val roomRoute = state.roomId2RoomRouteMap[ask.request.roomId]
        if (roomRoute == null) {
            return CenterRoomJoinAnswer.newBuilder()
                .setResponse(RoomJoinResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("目标群聊不存在"))
                .build()
        }

        val chatNodeId = state.resolveChatNodeId(roomRoute)
        if (chatNodeId == null) {
            return CenterRoomJoinAnswer.newBuilder()
                .setResponse(RoomJoinResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("房间服暂不可用"))
                .build()
        }

        // 2. 通过 RPC 通知目标 Chat 节点加入群聊并获取群历史消息与成员列表
        val chatJoinRoomAnswer = Cluster.callChat(chatNodeId) { stub ->
            stub.joinRoom(
                ChatJoinRoomAsk.newBuilder()
                    .setRoomId(roomRoute.roomId)
                    .setMember(onlinePlayer.toMemberRef())
                    .build(),
            )
        }
        if (chatJoinRoomAnswer == null || chatJoinRoomAnswer.code != ErrorCode.ErrOk) {
            return CenterRoomJoinAnswer.newBuilder()
                .setResponse(
                    RoomJoinResp.newBuilder()
                        .setCode(chatJoinRoomAnswer?.code ?: ErrorCode.ErrServerUnavailable)
                        .setMessage(chatJoinRoomAnswer?.message ?: "加入群聊失败"),
                )
                .build()
        }

        // 3. 更新内存在线成员与持久化成员集合，新增成员关系时写入 MongoDB
        val newlyJoined = roomRoute.onlineMemberIdSet.add(onlinePlayer.playerId)
        val membershipAdded = roomRoute.persistedMemberIdSet.add(onlinePlayer.playerId)
        roomRoute.playerId2MemberNameMap[onlinePlayer.playerId] = onlinePlayer.username
        onlinePlayer.joinedRoomIdSet.add(roomRoute.roomId)
        if (membershipAdded) {
            state.persistRoom(roomRoute)
        }

        // 4. 若为新上线进群则向全服广播群人数更新，并返回群信息、成员列表与历史消息
        if (newlyJoined) {
            val roomUpdatePush = RoomUpdatePush.newBuilder()
                .setRoom(roomRoute.toBrief(joined = false))
                .setDeleted(false)
                .build()
            val otherOnlinePlayers = state.playerId2OnlinePlayerMap.values.filter { it.playerId != onlinePlayer.playerId }
            state.broadcastToPlayers(otherOnlinePlayers, MsgId.MsgRoomUpdatePush, roomUpdatePush)
        }

        return CenterRoomJoinAnswer.newBuilder()
            .setResponse(
                RoomJoinResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("已加入群聊")
                    .setRoom(roomRoute.toBrief(joined = true))
                    .addAllMembers(chatJoinRoomAnswer.membersList)
                    .addAllHistory(chatJoinRoomAnswer.historyList)
                    .addAllDetailedMembers(roomRoute.toDetailedMembers(state.playerId2OnlinePlayerMap)),
            )
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor -> Chat.ChatRoomActor）玩家主动退出自定义群聊并移除持久化成员与管理权限。
     */
    suspend fun handleRoomLeave(state: CenterActorState, ask: CenterRoomLeaveAsk): CenterRoomLeaveAnswer {
        // 1. 校验登录态、群聊存在性、禁止退出公共大厅约束以及当前成员身份
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterRoomLeaveAnswer.newBuilder()
                .setResponse(RoomLeaveResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val roomRoute = state.roomId2RoomRouteMap[ask.request.roomId]
        if (roomRoute == null) {
            return CenterRoomLeaveAnswer.newBuilder()
                .setResponse(RoomLeaveResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("群聊不存在"))
                .build()
        }

        if (roomRoute.isLobby) {
            return CenterRoomLeaveAnswer.newBuilder()
                .setResponse(
                    RoomLeaveResp.newBuilder()
                        .setCode(ErrorCode.ErrRoomCannotLeaveLobby)
                        .setMessage("不能退出常驻公共大厅")
                        .setRoomId(roomRoute.roomId),
                )
                .build()
        }

        if (!roomRoute.isMember(onlinePlayer.playerId)) {
            return CenterRoomLeaveAnswer.newBuilder()
                .setResponse(
                    RoomLeaveResp.newBuilder()
                        .setCode(ErrorCode.ErrNotInRoom)
                        .setMessage("您尚未加入该群聊")
                        .setRoomId(roomRoute.roomId),
                )
                .build()
        }

        // 2. 执行退群流程（移除持久化成员、通知 Chat 节点并广播群更新）后返回结果
        state.leaveRoomRoute(onlinePlayer, roomRoute, playerStillOnline = true, removeMembership = true)
        return CenterRoomLeaveAnswer.newBuilder()
            .setResponse(
                RoomLeaveResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("已退出群聊")
                    .setRoomId(roomRoute.roomId),
            )
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）查询指定群聊的详细成员列表（含职级/在线态）与最新群公告。
     */
    suspend fun handleRoomMembers(state: CenterActorState, ask: CenterRoomMembersAsk): CenterRoomMembersAnswer {
        // 1. 确保群聊目录已恢复，并校验玩家登录态与目标群聊存在性
        state.ensureRestoredFromDb()
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterRoomMembersAnswer.newBuilder()
                .setResponse(RoomMembersResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val roomRoute = state.roomId2RoomRouteMap[ask.request.roomId]
        if (roomRoute == null) {
            return CenterRoomMembersAnswer.newBuilder()
                .setResponse(RoomMembersResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("群聊不存在"))
                .build()
        }

        // 2. 组装含职级与实时在线态的群成员列表及群概要返回客户端
        return CenterRoomMembersAnswer.newBuilder()
            .setResponse(
                RoomMembersResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setRoom(roomRoute.toBrief(joined = roomRoute.isMember(onlinePlayer.playerId)))
                    .addAllMembers(roomRoute.toDetailedMembers(state.playerId2OnlinePlayerMap)),
            )
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）群主任命或撤销群管理员职级，持久化落库并向全群广播变更通知。
     */
    suspend fun handleRoomSetRole(state: CenterActorState, ask: CenterRoomSetRoleAsk): CenterRoomSetRoleAnswer {
        // 1. 校验登录态、群聊存在性、群主操作权限以及目标成员与目标职级合法性
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterRoomSetRoleAnswer.newBuilder()
                .setResponse(RoomSetRoleResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val roomRoute = state.roomId2RoomRouteMap[ask.request.roomId]
        if (roomRoute == null) {
            return CenterRoomSetRoleAnswer.newBuilder()
                .setResponse(RoomSetRoleResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("群聊不存在"))
                .build()
        }

        if (roomRoute.isLobby || roomRoute.roleOf(onlinePlayer.playerId) != RoomRole.RoomRoleOwner) {
            return CenterRoomSetRoleAnswer.newBuilder()
                .setResponse(RoomSetRoleResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("仅群主可以任命或撤销管理员"))
                .build()
        }

        val targetPlayerId = ask.request.targetPlayerId
        if (targetPlayerId == onlinePlayer.playerId || !roomRoute.isMember(targetPlayerId)) {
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

        // 2. 更新群管理员集合并将群路由持久化至 MongoDB
        if (targetRole == RoomRole.RoomRoleAdmin) {
            roomRoute.adminPlayerIdSet.add(targetPlayerId)
        } else {
            roomRoute.adminPlayerIdSet.remove(targetPlayerId)
        }
        state.persistRoom(roomRoute)

        // 3. 构造系统提示与最新成员列表，向全群在线成员推送变更通知并返回操作结果
        val targetName = state.playerId2OnlinePlayerMap[targetPlayerId]?.username ?: roomRoute.playerId2MemberNameMap[targetPlayerId] ?: "玩家$targetPlayerId"
        val actionDesc = if (targetRole == RoomRole.RoomRoleAdmin) {
            "设为管理员"
        } else {
            "取消了管理员身份"
        }
        val systemMessage = buildRoomSystemMsg(state, roomRoute.roomId, "群主「${onlinePlayer.username}」将「$targetName」$actionDesc")
        val detailedMembers = roomRoute.toDetailedMembers(state.playerId2OnlinePlayerMap)

        val roomNoticePush = RoomNoticePush.newBuilder()
            .setRoomId(roomRoute.roomId)
            .setNotice(roomRoute.notice)
            .setOperatorName(onlinePlayer.username)
            .setKickedSelf(false)
            .addAllMembers(detailedMembers)
            .setSystemMessage(systemMessage)
            .build()
        val roomOnlinePlayers = roomRoute.onlineMemberIdSet.mapNotNull { state.playerId2OnlinePlayerMap[it] }
        state.broadcastToPlayers(roomOnlinePlayers, MsgId.MsgRoomNoticePush, roomNoticePush)

        return CenterRoomSetRoleAnswer.newBuilder()
            .setResponse(
                RoomSetRoleResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("群角色更新成功")
                    .setRoomId(roomRoute.roomId)
                    .addAllMembers(detailedMembers),
            )
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor -> Chat.ChatRoomActor）群主或管理员按职级权限移出群成员并推送被踢/成员更新通知。
     */
    suspend fun handleRoomKick(state: CenterActorState, ask: CenterRoomKickAsk): CenterRoomKickAnswer {
        // 1. 校验登录态、目标群聊非大厅、目标成员有效以及操作者职级高于被移出者
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterRoomKickAnswer.newBuilder()
                .setResponse(RoomKickResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val roomRoute = state.roomId2RoomRouteMap[ask.request.roomId]
        if (roomRoute == null) {
            return CenterRoomKickAnswer.newBuilder()
                .setResponse(RoomKickResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("群聊不存在"))
                .build()
        }

        if (roomRoute.isLobby) {
            return CenterRoomKickAnswer.newBuilder()
                .setResponse(RoomKickResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("不能从常驻公共大厅踢人"))
                .build()
        }

        val targetPlayerId = ask.request.targetPlayerId
        if (targetPlayerId == onlinePlayer.playerId || !roomRoute.isMember(targetPlayerId)) {
            return CenterRoomKickAnswer.newBuilder()
                .setResponse(RoomKickResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("目标群成员无效"))
                .build()
        }

        val operatorRole = roomRoute.roleOf(onlinePlayer.playerId)
        val targetRole = roomRoute.roleOf(targetPlayerId)
        if (operatorRole == RoomRole.RoomRoleMember || operatorRole.number <= targetRole.number) {
            return CenterRoomKickAnswer.newBuilder()
                .setResponse(RoomKickResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("权限不足，无法移出该群成员"))
                .build()
        }

        // 2. 从群路由移除目标玩家的在线/持久化成员与管理权限并落库
        val targetOnlinePlayer = state.playerId2OnlinePlayerMap[targetPlayerId]
        val targetName = targetOnlinePlayer?.username ?: roomRoute.playerId2MemberNameMap[targetPlayerId] ?: "玩家$targetPlayerId"

        roomRoute.onlineMemberIdSet.remove(targetPlayerId)
        roomRoute.persistedMemberIdSet.remove(targetPlayerId)
        roomRoute.adminPlayerIdSet.remove(targetPlayerId)
        roomRoute.playerId2MemberNameMap.remove(targetPlayerId)
        state.persistRoom(roomRoute)

        // 3. 若被移出者当前在线，同步更新其已加群集合并通知 Chat 节点移出该成员
        if (targetOnlinePlayer != null) {
            targetOnlinePlayer.joinedRoomIdSet.remove(roomRoute.roomId)
            Cluster.callChat(roomRoute.chatNodeId) { stub ->
                stub.leaveRoom(
                    ChatLeaveRoomAsk.newBuilder()
                        .setRoomId(roomRoute.roomId)
                        .setPlayerId(targetPlayerId)
                        .setUsername(targetName)
                        .setPlayerStillOnline(true)
                        .build(),
                )
            }
        }

        // 4. 分别向被移出者推送踢出通知、向群内剩余在线成员推送成员更新、向全服推送群概要变更
        val systemMessage = buildRoomSystemMsg(state, roomRoute.roomId, "「$targetName」已被「${onlinePlayer.username}」移出群聊")
        val detailedMembers = roomRoute.toDetailedMembers(state.playerId2OnlinePlayerMap)

        if (targetOnlinePlayer != null) {
            val kickedRoomNoticePush = RoomNoticePush.newBuilder()
                .setRoomId(roomRoute.roomId)
                .setNotice(roomRoute.notice)
                .setOperatorName(onlinePlayer.username)
                .setKickedSelf(true)
                .setSystemMessage(systemMessage)
                .build()
            state.broadcastToPlayers(listOf(targetOnlinePlayer), MsgId.MsgRoomNoticePush, kickedRoomNoticePush)
        }

        val remainingRoomNoticePush = RoomNoticePush.newBuilder()
            .setRoomId(roomRoute.roomId)
            .setNotice(roomRoute.notice)
            .setOperatorName(onlinePlayer.username)
            .setKickedSelf(false)
            .addAllMembers(detailedMembers)
            .setSystemMessage(systemMessage)
            .build()
        val roomOnlinePlayers = roomRoute.onlineMemberIdSet.mapNotNull { state.playerId2OnlinePlayerMap[it] }
        state.broadcastToPlayers(roomOnlinePlayers, MsgId.MsgRoomNoticePush, remainingRoomNoticePush)

        val roomUpdatePush = RoomUpdatePush.newBuilder()
            .setRoom(roomRoute.toBrief(joined = false))
            .setDeleted(false)
            .build()
        state.broadcastToPlayers(state.playerId2OnlinePlayerMap.values, MsgId.MsgRoomUpdatePush, roomUpdatePush)

        return CenterRoomKickAnswer.newBuilder()
            .setResponse(
                RoomKickResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("已将「$targetName」移出群聊")
                    .setRoomId(roomRoute.roomId)
                    .addAllMembers(detailedMembers),
            )
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）群主或管理员更新置顶群公告，落库并向群成员及全服同步推送。
     */
    suspend fun handleRoomUpdateNotice(
        state: CenterActorState,
        ask: CenterRoomUpdateNoticeAsk,
    ): CenterRoomUpdateNoticeAnswer {
        // 1. 校验登录态、目标群聊存在性、群主/管理员权限及公告长度上限
        val globalConfig = GlobalConfigModule.global
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterRoomUpdateNoticeAnswer.newBuilder()
                .setResponse(RoomUpdateNoticeResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val roomRoute = state.roomId2RoomRouteMap[ask.request.roomId]
        if (roomRoute == null) {
            return CenterRoomUpdateNoticeAnswer.newBuilder()
                .setResponse(RoomUpdateNoticeResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("群聊不存在"))
                .build()
        }

        val role = roomRoute.roleOf(onlinePlayer.playerId)
        if (roomRoute.isLobby || (role != RoomRole.RoomRoleOwner && role != RoomRole.RoomRoleAdmin)) {
            return CenterRoomUpdateNoticeAnswer.newBuilder()
                .setResponse(RoomUpdateNoticeResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("仅群主或管理员可以发布群公告"))
                .build()
        }

        val notice = ask.request.notice.trim()
        if (notice.length > globalConfig.maxNoticeLen) {
            return CenterRoomUpdateNoticeAnswer.newBuilder()
                .setResponse(
                    RoomUpdateNoticeResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("群公告长度不能超过 ${globalConfig.maxNoticeLen} 个字符"),
                )
                .build()
        }

        // 2. 更新群公告文本并持久化写入 MongoDB
        roomRoute.notice = notice
        state.persistRoom(roomRoute)

        // 3. 向群内在线成员推送公告变更系统通知，并向全服广播最新群概要后返回结果
        val contentText = if (notice.isEmpty()) {
            "「${onlinePlayer.username}」清空了群公告"
        } else {
            "「${onlinePlayer.username}」发布了群公告：$notice"
        }
        val systemMessage = buildRoomSystemMsg(state, roomRoute.roomId, contentText)
        val detailedMembers = roomRoute.toDetailedMembers(state.playerId2OnlinePlayerMap)

        val roomNoticePush = RoomNoticePush.newBuilder()
            .setRoomId(roomRoute.roomId)
            .setNotice(roomRoute.notice)
            .setOperatorName(onlinePlayer.username)
            .setKickedSelf(false)
            .addAllMembers(detailedMembers)
            .setSystemMessage(systemMessage)
            .build()
        val roomOnlinePlayers = roomRoute.onlineMemberIdSet.mapNotNull { state.playerId2OnlinePlayerMap[it] }
        state.broadcastToPlayers(roomOnlinePlayers, MsgId.MsgRoomNoticePush, roomNoticePush)

        val roomUpdatePush = RoomUpdatePush.newBuilder()
            .setRoom(roomRoute.toBrief(joined = false))
            .setDeleted(false)
            .build()
        state.broadcastToPlayers(state.playerId2OnlinePlayerMap.values, MsgId.MsgRoomUpdatePush, roomUpdatePush)

        return CenterRoomUpdateNoticeAnswer.newBuilder()
            .setResponse(
                RoomUpdateNoticeResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("群公告已更新")
                    .setRoom(roomRoute.toBrief(joined = true)),
            )
            .build()
    }

    /*
     功能：构造群管理事件对应的系统通知消息结构。
     */
    private suspend fun buildRoomSystemMsg(state: CenterActorState, roomId: Long, content: String): ChatMessage {
        return ChatMessage.newBuilder()
            .setMessageId(state.allocatePrivateMessageId())
            .setChannel(ChatChannel.ChatChannelRoom)
            .setMessageType(ChatMessageType.ChatMessageSystem)
            .setRoomId(roomId)
            .setSenderPlayerId(ChatConstants.SYSTEM_PLAYER_ID)
            .setSenderName(ChatConstants.SYSTEM_SENDER_NAME)
            .setContent(content)
            .setTimestamp(System.currentTimeMillis())
            .build()
    }
}
