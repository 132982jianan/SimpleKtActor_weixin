package chat.server.modules.room.manager

import chat.common.actor.Actor
import chat.common.constant.ChatConstants
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.mongo.Db
import chat.common.rpc.Cluster
import chat.common.service.IService
import chat.proto.ChatMessagePush
import chat.proto.ErrorCode
import chat.proto.MsgId
import chat.proto.RoomMemberEventPush
import chat.rpc.proto.ChatCreateRoomAnswer
import chat.rpc.proto.ChatCreateRoomAsk
import chat.rpc.proto.ChatJoinRoomAnswer
import chat.rpc.proto.ChatJoinRoomAsk
import chat.rpc.proto.ChatLeaveRoomAnswer
import chat.rpc.proto.ChatLeaveRoomAsk
import chat.rpc.proto.ChatMemberRef
import chat.rpc.proto.ChatRoomHistoryAnswer
import chat.rpc.proto.ChatRoomHistoryAsk
import chat.rpc.proto.ChatRoomSendAnswer
import chat.rpc.proto.ChatRoomSendAsk
import chat.rpc.proto.GameBatchPushAsk
import chat.rpc.proto.GamePushSessionAsk
import chat.server.modules.room.model.ChatRoomActorId
import chat.server.modules.room.model.ChatRoomActorState
import chat.server.modules.room.model.RoomMember
import com.google.protobuf.MessageLite
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * 聊天室房间内状态与群聊广播管理器（由 ChatRoomService 对外暴露）：
 * 支持从 MongoDB 恢复最近 maxHistorySize（200）条历史记录，群组不会因无人在线而被销毁。
 */
object ChatRoomManager : IService {

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）初始化或确保群聊房间就绪，从 MongoDB 加载最近历史消息。
     */
    suspend fun handleCreateRoom(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatCreateRoomAsk,
    ): ChatCreateRoomAnswer {
        // 1. 首次访问时初始化房间内存状态并从 MongoDB 恢复最近历史消息
        if (!actor.hasState()) {
            val hasCreator = ask.hasCreator() && ask.creator.playerId > 0L
            val creatorPlayerId = if (hasCreator) {
                ask.creator.playerId
            } else {
                ChatConstants.SYSTEM_PLAYER_ID
            }
            val creatorName = if (hasCreator) {
                ask.creator.username
            } else {
                ChatConstants.SYSTEM_SENDER_NAME
            }
            val state = ChatRoomActorState(
                roomId = ask.roomId,
                roomName = ask.roomName,
                isLobby = ask.isLobby,
                creatorPlayerId = creatorPlayerId,
                creatorName = creatorName,
                createdAt = System.currentTimeMillis(),
            )
            state.loadHistoryFromDb()
            actor.state = state

            // 2. 若指定了创建者，将其加入在线成员表并在无历史记录时追加建群系统消息
            if (hasCreator) {
                val creatorRoomMember = ask.creator.toMember()
                state.playerId2RoomMemberMap[creatorRoomMember.playerId] = creatorRoomMember
                if (state.history.isEmpty()) {
                    state.appendSystemMessage("${creatorRoomMember.username} 创建了群聊「${state.roomName}」")
                }
            }
            logger.info {
                "ChatRoomActor 初始化完成: roomId=${state.roomId}, name=${state.roomName}, isLobby=${state.isLobby}, restoredHistory=${state.history.size}"
            }
        }

        // 3. 组装房间概况、在线成员列表与历史消息返回给 Center
        val state = actor.state
        val memberBriefList = state.playerId2RoomMemberMap.values.map { it.toBrief(online = true) }
        return ChatCreateRoomAnswer.newBuilder()
            .setCode(ErrorCode.ErrOk)
            .setMessage("群聊就绪")
            .setRoom(state.toBrief(joined = ask.hasCreator() && state.playerId2RoomMemberMap.containsKey(ask.creator.playerId)))
            .addAllMembers(memberBriefList)
            .addAllHistory(state.history)
            .build()
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）将玩家加入房间在线成员表并向其余在线成员广播进群事件。
     */
    suspend fun handleJoinRoom(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatJoinRoomAsk,
    ): ChatJoinRoomAnswer {
        // 1. 获取或从 MongoDB 按需恢复房间状态
        val state = ensureRoomState(actor, ask.roomId)
        if (state == null) {
            return ChatJoinRoomAnswer.newBuilder()
                .setCode(ErrorCode.ErrRoomNotFound)
                .setMessage("目标群聊不存在")
                .build()
        }

        // 2. 更新在线成员表，若为首次进群则记录系统消息并向其余成员广播进群事件
        val roomMember = ask.member.toMember()
        val existed = state.playerId2RoomMemberMap.containsKey(roomMember.playerId)
        state.playerId2RoomMemberMap[roomMember.playerId] = roomMember

        if (!existed) {
            val joinSysMsg = state.appendSystemMessage("${roomMember.username} 进入了${state.roomName}")
            val eventPush = RoomMemberEventPush.newBuilder()
                .setRoomId(state.roomId)
                .setRoomName(state.roomName)
                .setPlayer(roomMember.toBrief(online = true))
                .setJoined(true)
                .setMemberCount(state.playerId2RoomMemberMap.size)
                .setSystemMessage(joinSysMsg)
                .build()
            val otherRoomMembers = state.playerId2RoomMemberMap.values.filter { it.playerId != roomMember.playerId }
            pushToMembers(otherRoomMembers, MsgId.MsgRoomMemberEventPush, eventPush)
        }

        // 3. 返回最新房间信息、在线成员列表与历史消息
        return ChatJoinRoomAnswer.newBuilder()
            .setCode(ErrorCode.ErrOk)
            .setMessage("已加入群聊")
            .setRoom(state.toBrief(joined = true))
            .addAllMembers(state.playerId2RoomMemberMap.values.map { it.toBrief(online = true) })
            .addAllHistory(state.history)
            .setNewlyJoined(!existed)
            .build()
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）将玩家移出房间在线成员表并向剩余成员广播离群或离线事件。
     */
    suspend fun handleLeaveRoom(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatLeaveRoomAsk,
    ): ChatLeaveRoomAnswer {
        // 1. 校验房间状态并从在线成员表中移除目标玩家
        if (!actor.hasState()) {
            return ChatLeaveRoomAnswer.newBuilder()
                .setCode(ErrorCode.ErrRoomNotFound)
                .setMessage("群聊不存在")
                .build()
        }
        val state = actor.state
        val removedRoomMember = state.playerId2RoomMemberMap.remove(ask.playerId)
        if (removedRoomMember == null) {
            return ChatLeaveRoomAnswer.newBuilder()
                .setCode(ErrorCode.ErrNotInRoom)
                .setMessage("未加入该群聊")
                .setRemainingMemberCount(state.playerId2RoomMemberMap.size)
                .setRoom(state.toBrief(joined = false))
                .build()
        }

        // 2. 生成退群或离线系统消息并向房间内剩余成员广播离开事件
        val leaveText = if (ask.playerStillOnline) {
            "${removedRoomMember.username} 退出了${state.roomName}"
        } else {
            "${removedRoomMember.username} 离线了"
        }
        val leaveSysMsg = state.appendSystemMessage(leaveText)
        val eventPush = RoomMemberEventPush.newBuilder()
            .setRoomId(state.roomId)
            .setRoomName(state.roomName)
            .setPlayer(removedRoomMember.toBrief(online = ask.playerStillOnline))
            .setJoined(false)
            .setMemberCount(state.playerId2RoomMemberMap.size)
            .setSystemMessage(leaveSysMsg)
            .build()
        pushToMembers(state.playerId2RoomMemberMap.values, MsgId.MsgRoomMemberEventPush, eventPush)

        // 3. 群聊持久化保留（不因无人在线而销毁），返回剩余人数与房间概况
        return ChatLeaveRoomAnswer.newBuilder()
            .setCode(ErrorCode.ErrOk)
            .setMessage("已离开群聊")
            .setDestroyed(false)
            .setRemainingMemberCount(state.playerId2RoomMemberMap.size)
            .setRoom(state.toBrief(joined = false))
            .build()
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor -> Game.SessionActor）保存群聊文本消息并广播给房间内全部在线成员。
     */
    suspend fun handleSendMessage(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatRoomSendAsk,
    ): ChatRoomSendAnswer {
        // 1. 获取或按需恢复房间状态，校验发送者是否已加入该群聊
        val state = ensureRoomState(actor, ask.roomId)
        if (state == null) {
            return ChatRoomSendAnswer.newBuilder()
                .setCode(ErrorCode.ErrRoomNotFound)
                .setMessage("目标群聊不存在")
                .build()
        }
        if (!state.playerId2RoomMemberMap.containsKey(ask.senderPlayerId)) {
            return ChatRoomSendAnswer.newBuilder()
                .setCode(ErrorCode.ErrNotInRoom)
                .setMessage("请先加入群聊后再发言")
                .build()
        }

        // 2. 生成并持久化群聊文本消息，向房间内全体在线成员广播推送
        val chatMsg = state.appendTextMessage(ask.senderPlayerId, ask.senderName, ask.content)
        val push = ChatMessagePush.newBuilder().setChatMessage(chatMsg).build()
        pushToMembers(state.playerId2RoomMemberMap.values, MsgId.MsgChatMessagePush, push)

        // 3. 返回包含已落库消息体的成功响应
        return ChatRoomSendAnswer.newBuilder()
            .setCode(ErrorCode.ErrOk)
            .setChatMessage(chatMsg)
            .build()
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）校验成员身份后返回房间最近历史消息列表。
     */
    suspend fun handleGetHistory(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatRoomHistoryAsk,
    ): ChatRoomHistoryAnswer {
        // 1. 获取或按需恢复房间状态，校验请求者是否为房间在线成员
        val state = ensureRoomState(actor, ask.roomId)
        if (state == null) {
            return ChatRoomHistoryAnswer.newBuilder()
                .setCode(ErrorCode.ErrRoomNotFound)
                .setMessage("群聊不存在")
                .build()
        }
        if (!state.playerId2RoomMemberMap.containsKey(ask.requesterPlayerId)) {
            return ChatRoomHistoryAnswer.newBuilder()
                .setCode(ErrorCode.ErrNotInRoom)
                .setMessage("请先加入该群聊")
                .build()
        }

        // 2. 按全局配置上限裁剪查询条数并返回最近历史消息
        val maxLimit = GlobalConfigModule.global.maxHistorySize
        val limit = if (ask.limit in 1..maxLimit) {
            ask.limit
        } else {
            maxLimit
        }
        return ChatRoomHistoryAnswer.newBuilder()
            .setCode(ErrorCode.ErrOk)
            .addAllMessages(state.history.takeLast(limit))
            .build()
    }

    /*
     功能：（Chat.ChatRoomActor -> Game.SessionActor）按目标 Game 节点聚合，批量或单播下发群聊消息与事件推送。
     */
    private fun pushToMembers(members: Collection<RoomMember>, msgId: MsgId, payload: MessageLite) {
        if (members.isEmpty()) {
            return
        }
        // 1. 序列化下行载荷并按目标 Game 节点聚合在线会话 ID
        val body = payload.toByteString()
        val gameId2SessionIdListMap = members.groupBy({ it.gameId }, { it.sessionId })

        // 2. 按每个 Game 节点的会话数量分别走单播或批量 RPC 推送
        for ((gameId, sessionIdList) in gameId2SessionIdListMap) {
            if (sessionIdList.size == 1) {
                Cluster.postGameByName(gameId) { stub ->
                    stub.pushToSession(
                        GamePushSessionAsk.newBuilder()
                            .setSessionId(sessionIdList[0])
                            .setMsgId(msgId)
                            .setBody(body)
                            .build(),
                    )
                }
            } else {
                Cluster.postGameByName(gameId) { stub ->
                    stub.batchPush(
                        GameBatchPushAsk.newBuilder()
                            .addAllSessionIds(sessionIdList)
                            .setMsgId(msgId)
                            .setBody(body)
                            .build(),
                    )
                }
            }
        }
    }

    /*
     功能：获取房间 Actor 内存状态；若首次访问或节点迁移后尚未加载，则直接从 MongoDB 按需恢复房间元信息与最近历史。
     */
    private suspend fun ensureRoomState(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        roomId: Long,
    ): ChatRoomActorState? {
        // 1. 已挂载内存状态时直接复用
        if (actor.hasState()) {
            return actor.state
        }

        // 2. 首次访问或节点迁移后从 MongoDB 查询群聊元信息，不存在则关闭空 Actor
        val dbChatRoom = Db.dbChatRoom.findOne(roomId)
        if (dbChatRoom == null) {
            actor.close()
            return null
        }

        // 3. 重建房间状态并恢复最近历史消息后绑定到 Actor
        val state = ChatRoomActorState(
            roomId = dbChatRoom._id,
            roomName = dbChatRoom.roomName,
            isLobby = dbChatRoom.isLobby,
            creatorPlayerId = dbChatRoom.creatorPlayerId,
            creatorName = dbChatRoom.creatorName,
            createdAt = dbChatRoom.createdAt,
        )
        state.loadHistoryFromDb()
        actor.state = state
        logger.info {
            "ChatRoomActor 按需从 MongoDB 恢复完成: roomId=${state.roomId}, name=${state.roomName}, isLobby=${state.isLobby}, restoredHistory=${state.history.size}"
        }
        return state
    }

    /*
     功能：将跨节点 RPC 传递的 ChatMemberRef 转换为房间内成员对象 RoomMember。
     */
    private fun ChatMemberRef.toMember(): RoomMember {
        return RoomMember(
            playerId = playerId,
            username = username,
            gameId = gameId,
            sessionId = sessionId,
            loginTime = loginTime,
        )
    }
}
