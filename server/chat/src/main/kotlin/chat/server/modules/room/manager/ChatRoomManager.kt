package chat.server.modules.room.manager

import chat.common.actor.Actor
import chat.common.modules.config.module.GlobalConfigModule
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

    suspend fun handleCreateRoom(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatCreateRoomAsk,
    ): ChatCreateRoomAnswer {
        if (!actor.hasState()) {
            val hasCreator = ask.hasCreator() && ask.creator.playerId > 0L
            val state = ChatRoomActorState(
                roomId = ask.roomId,
                roomName = ask.roomName,
                isLobby = ask.isLobby,
                creatorPlayerId = if (hasCreator) ask.creator.playerId else 0L,
                creatorName = if (hasCreator) ask.creator.username else "系统",
                createdAt = System.currentTimeMillis(),
            )
            state.loadHistoryFromDb()
            actor.state = state
            if (hasCreator) {
                val creator = ask.creator.toMember()
                state.members[creator.playerId] = creator
                if (state.history.isEmpty()) {
                    state.appendSystemMessage("${creator.username} 创建了群聊「${state.roomName}」")
                }
            }
            logger.info {
                "ChatRoomActor 初始化完成: roomId=${state.roomId}, name=${state.roomName}, isLobby=${state.isLobby}, restoredHistory=${state.history.size}"
            }
        }
        val state = actor.state
        val members = state.members.values.map { it.toBrief(online = true) }
        return ChatCreateRoomAnswer.newBuilder()
            .setCode(ErrorCode.ErrOk)
            .setMessage("群聊就绪")
            .setRoom(state.toBrief(joined = ask.hasCreator() && state.members.containsKey(ask.creator.playerId)))
            .addAllMembers(members)
            .addAllHistory(state.history)
            .build()
    }

    suspend fun handleJoinRoom(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatJoinRoomAsk,
    ): ChatJoinRoomAnswer {
        if (!actor.hasState()) {
            return ChatJoinRoomAnswer.newBuilder()
                .setCode(ErrorCode.ErrRoomNotFound)
                .setMessage("目标群聊不存在")
                .build()
        }
        val state = actor.state
        val member = ask.member.toMember()
        val existed = state.members.containsKey(member.playerId)
        state.members[member.playerId] = member

        if (!existed) {
            val joinSysMsg = state.appendSystemMessage("${member.username} 进入了${state.roomName}")
            val eventPush = RoomMemberEventPush.newBuilder()
                .setRoomId(state.roomId)
                .setRoomName(state.roomName)
                .setPlayer(member.toBrief(online = true))
                .setJoined(true)
                .setMemberCount(state.members.size)
                .setSystemMessage(joinSysMsg)
                .build()
            val others = state.members.values.filter { it.playerId != member.playerId }
            pushToMembers(others, MsgId.MsgRoomMemberEventPush, eventPush)
        }

        return ChatJoinRoomAnswer.newBuilder()
            .setCode(ErrorCode.ErrOk)
            .setMessage("已加入群聊")
            .setRoom(state.toBrief(joined = true))
            .addAllMembers(state.members.values.map { it.toBrief(online = true) })
            .addAllHistory(state.history)
            .setNewlyJoined(!existed)
            .build()
    }

    suspend fun handleLeaveRoom(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatLeaveRoomAsk,
    ): ChatLeaveRoomAnswer {
        if (!actor.hasState()) {
            return ChatLeaveRoomAnswer.newBuilder()
                .setCode(ErrorCode.ErrRoomNotFound)
                .setMessage("群聊不存在")
                .build()
        }
        val state = actor.state
        val removed = state.members.remove(ask.playerId)
        if (removed == null) {
            return ChatLeaveRoomAnswer.newBuilder()
                .setCode(ErrorCode.ErrNotInRoom)
                .setMessage("未加入该群聊")
                .setRemainingMemberCount(state.members.size)
                .setRoom(state.toBrief(joined = false))
                .build()
        }

        val leaveText = if (ask.playerStillOnline) "${removed.username} 退出了${state.roomName}" else "${removed.username} 离线了"
        val leaveSysMsg = state.appendSystemMessage(leaveText)
        val eventPush = RoomMemberEventPush.newBuilder()
            .setRoomId(state.roomId)
            .setRoomName(state.roomName)
            .setPlayer(removed.toBrief(online = ask.playerStillOnline))
            .setJoined(false)
            .setMemberCount(state.members.size)
            .setSystemMessage(leaveSysMsg)
            .build()
        pushToMembers(state.members.values, MsgId.MsgRoomMemberEventPush, eventPush)

        // 群聊持久化保留，不再因无人在线而自动销毁
        return ChatLeaveRoomAnswer.newBuilder()
            .setCode(ErrorCode.ErrOk)
            .setMessage("已离开群聊")
            .setDestroyed(false)
            .setRemainingMemberCount(state.members.size)
            .setRoom(state.toBrief(joined = false))
            .build()
    }

    suspend fun handleSendMessage(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatRoomSendAsk,
    ): ChatRoomSendAnswer {
        if (!actor.hasState()) {
            return ChatRoomSendAnswer.newBuilder()
                .setCode(ErrorCode.ErrRoomNotFound)
                .setMessage("目标群聊不存在")
                .build()
        }
        val state = actor.state
        if (!state.members.containsKey(ask.senderPlayerId)) {
            return ChatRoomSendAnswer.newBuilder()
                .setCode(ErrorCode.ErrNotInRoom)
                .setMessage("请先加入群聊后再发言")
                .build()
        }
        val chatMsg = state.appendTextMessage(ask.senderPlayerId, ask.senderName, ask.content)
        val push = ChatMessagePush.newBuilder().setChatMessage(chatMsg).build()
        pushToMembers(state.members.values, MsgId.MsgChatMessagePush, push)

        return ChatRoomSendAnswer.newBuilder()
            .setCode(ErrorCode.ErrOk)
            .setChatMessage(chatMsg)
            .build()
    }

    fun handleGetHistory(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatRoomHistoryAsk,
    ): ChatRoomHistoryAnswer {
        if (!actor.hasState()) {
            return ChatRoomHistoryAnswer.newBuilder()
                .setCode(ErrorCode.ErrRoomNotFound)
                .setMessage("群聊不存在")
                .build()
        }
        val state = actor.state
        if (!state.members.containsKey(ask.requesterPlayerId)) {
            return ChatRoomHistoryAnswer.newBuilder()
                .setCode(ErrorCode.ErrNotInRoom)
                .setMessage("请先加入该群聊")
                .build()
        }
        val maxLimit = GlobalConfigModule.global.maxHistorySize
        val limit = if (ask.limit in 1..maxLimit) ask.limit else maxLimit
        return ChatRoomHistoryAnswer.newBuilder()
            .setCode(ErrorCode.ErrOk)
            .addAllMessages(state.history.takeLast(limit))
            .build()
    }

    private fun pushToMembers(members: Collection<RoomMember>, msgId: MsgId, payload: MessageLite) {
        if (members.isEmpty()) return
        val body = payload.toByteString()
        val grouped = members.groupBy({ it.gameId }, { it.sessionId })
        for ((gameId, sessionIds) in grouped) {
            if (sessionIds.size == 1) {
                Cluster.postGameByName(gameId) { stub ->
                    stub.pushToSession(
                        GamePushSessionAsk.newBuilder()
                            .setSessionId(sessionIds[0])
                            .setMsgId(msgId)
                            .setBody(body)
                            .build(),
                    )
                }
            } else {
                Cluster.postGameByName(gameId) { stub ->
                    stub.batchPush(
                        GameBatchPushAsk.newBuilder()
                            .addAllSessionIds(sessionIds)
                            .setMsgId(msgId)
                            .setBody(body)
                            .build(),
                    )
                }
            }
        }
    }

    private fun ChatMemberRef.toMember(): RoomMember =
        RoomMember(
            playerId = playerId,
            username = username,
            gameId = gameId,
            sessionId = sessionId,
            loginTime = loginTime,
        )
}
