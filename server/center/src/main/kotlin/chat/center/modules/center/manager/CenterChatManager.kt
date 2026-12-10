package chat.center.modules.center.manager

import chat.center.modules.center.model.CenterActorState
import chat.center.modules.center.model.SessionKey
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.rpc.Cluster
import chat.common.service.IService
import chat.proto.ChatChannel
import chat.proto.ChatHistoryResp
import chat.proto.ChatMessage
import chat.proto.ChatMessagePush
import chat.proto.ChatMessageType
import chat.proto.ChatSendResp
import chat.proto.ErrorCode
import chat.proto.MsgId
import chat.rpc.proto.CenterChatHistoryAnswer
import chat.rpc.proto.CenterChatHistoryAsk
import chat.rpc.proto.CenterChatSendAnswer
import chat.rpc.proto.CenterChatSendAsk
import chat.rpc.proto.ChatRoomHistoryAsk
import chat.rpc.proto.ChatRoomSendAsk

/**
 * Center 群聊路由转发（至对应 Chat 房间服）与可持久化 1 对 1 私聊管理器（由 CenterService 对外暴露）。
 */
object CenterChatManager : IService {

    suspend fun handleChatSend(state: CenterActorState, ask: CenterChatSendAsk): CenterChatSendAnswer {
        val cfg = GlobalConfigModule.global
        val sender = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterChatSendAnswer.newBuilder()
                .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val req = ask.request
        val content = req.content.trim()
        if (content.isEmpty() || content.length > cfg.maxMessageLen) {
            return CenterChatSendAnswer.newBuilder()
                .setResponse(
                    ChatSendResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("消息内容不能为空且不能超过 ${cfg.maxMessageLen} 个字符"),
                )
                .build()
        }

        return when (req.channel) {
            ChatChannel.ChatChannelRoom -> {
                val route = state.rooms[req.roomId]
                    ?: return CenterChatSendAnswer.newBuilder()
                        .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("目标群聊不存在"))
                        .build()

                if (!route.onlineMemberIds.contains(sender.playerId)) {
                    return CenterChatSendAnswer.newBuilder()
                        .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ErrNotInRoom).setMessage("请先加入群聊后再发言"))
                        .build()
                }

                val roomAnswer = Cluster.callChat(route.chatNodeId) { stub ->
                    stub.sendMessage(
                        ChatRoomSendAsk.newBuilder()
                            .setRoomId(route.roomId)
                            .setSenderPlayerId(sender.playerId)
                            .setSenderName(sender.username)
                            .setContent(content)
                            .build(),
                    )
                }
                if (roomAnswer == null) {
                    return CenterChatSendAnswer.newBuilder()
                        .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("房间服暂不可用"))
                        .build()
                }
                CenterChatSendAnswer.newBuilder()
                    .setResponse(
                        ChatSendResp.newBuilder()
                            .setCode(roomAnswer.code)
                            .setMessage(roomAnswer.message)
                            .also { if (roomAnswer.hasChatMessage()) it.chatMessage = roomAnswer.chatMessage },
                    )
                    .build()
            }

            ChatChannel.ChatChannelPrivate -> {
                val targetName = req.targetUsername.trim()
                val resolvedTarget = when {
                    req.targetPlayerId > 0L -> state.resolvePlayerById(req.targetPlayerId)
                        ?: targetName.takeIf { it.isNotEmpty() }?.let { state.resolvePlayerByName(it) }
                    targetName.isNotEmpty() -> state.resolvePlayerByName(targetName)
                    else -> null
                } ?: return CenterChatSendAnswer.newBuilder()
                    .setResponse(
                        ChatSendResp.newBuilder()
                            .setCode(ErrorCode.ErrTargetPlayerOffline)
                            .setMessage("私聊对象不存在"),
                    )
                    .build()

                val (targetPlayerId, targetUsername) = resolvedTarget
                if (targetPlayerId == sender.playerId || targetUsername == sender.username) {
                    return CenterChatSendAnswer.newBuilder()
                        .setResponse(
                            ChatSendResp.newBuilder()
                                .setCode(ErrorCode.ErrCannotPrivateSelf)
                                .setMessage("不能给自己发送私聊消息"),
                        )
                        .build()
                }

                val chatMsg = ChatMessage.newBuilder()
                    .setMessageId(state.allocatePrivateMessageId())
                    .setChannel(ChatChannel.ChatChannelPrivate)
                    .setMessageType(ChatMessageType.ChatMessageText)
                    .setRoomId(0L)
                    .setSenderPlayerId(sender.playerId)
                    .setSenderName(sender.username)
                    .setTargetPlayerId(targetPlayerId)
                    .setTargetUsername(targetUsername)
                    .setContent(content)
                    .setTimestamp(System.currentTimeMillis())
                    .build()
                val key = state.privateHistoryKey(sender.username, targetUsername)
                state.appendPrivateHistory(key, chatMsg)

                val recipients = buildList {
                    add(sender)
                    state.onlineUsersById[targetPlayerId]?.let { add(it) }
                }
                val push = ChatMessagePush.newBuilder().setChatMessage(chatMsg).build()
                state.broadcastToUsers(recipients, MsgId.MsgChatMessagePush, push)

                CenterChatSendAnswer.newBuilder()
                    .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ErrOk).setChatMessage(chatMsg))
                    .build()
            }

            else -> CenterChatSendAnswer.newBuilder()
                .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("未知聊天频道类型"))
                .build()
        }
    }

    suspend fun handleChatHistory(state: CenterActorState, ask: CenterChatHistoryAsk): CenterChatHistoryAnswer {
        val cfg = GlobalConfigModule.global
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterChatHistoryAnswer.newBuilder()
                .setResponse(ChatHistoryResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val req = ask.request
        val limit = if (req.limit in 1..cfg.maxHistorySize) req.limit else cfg.maxHistorySize

        return when (req.channel) {
            ChatChannel.ChatChannelRoom -> {
                val route = state.rooms[req.roomId]
                    ?: return CenterChatHistoryAnswer.newBuilder()
                        .setResponse(
                            ChatHistoryResp.newBuilder()
                                .setCode(ErrorCode.ErrRoomNotFound)
                                .setMessage("群聊不存在")
                                .setChannel(ChatChannel.ChatChannelRoom)
                                .setRoomId(req.roomId),
                        )
                        .build()

                if (!route.onlineMemberIds.contains(user.playerId)) {
                    return CenterChatHistoryAnswer.newBuilder()
                        .setResponse(
                            ChatHistoryResp.newBuilder()
                                .setCode(ErrorCode.ErrNotInRoom)
                                .setMessage("请先加入该群聊")
                                .setChannel(ChatChannel.ChatChannelRoom)
                                .setRoomId(route.roomId),
                        )
                        .build()
                }

                if (!state.ensureRoomMounted(route)) {
                    return CenterChatHistoryAnswer.newBuilder()
                        .setResponse(
                            ChatHistoryResp.newBuilder()
                                .setCode(ErrorCode.ErrServerUnavailable)
                                .setMessage("房间服暂不可用")
                                .setChannel(ChatChannel.ChatChannelRoom)
                                .setRoomId(route.roomId),
                        )
                        .build()
                }

                val roomHist = Cluster.callChat(route.chatNodeId) { stub ->
                    stub.getHistory(
                        ChatRoomHistoryAsk.newBuilder()
                            .setRoomId(route.roomId)
                            .setRequesterPlayerId(user.playerId)
                            .setLimit(limit)
                            .build(),
                    )
                }
                if (roomHist == null) {
                    return CenterChatHistoryAnswer.newBuilder()
                        .setResponse(
                            ChatHistoryResp.newBuilder()
                                .setCode(ErrorCode.ErrServerUnavailable)
                                .setMessage("房间服暂不可用")
                                .setChannel(ChatChannel.ChatChannelRoom)
                                .setRoomId(route.roomId),
                        )
                        .build()
                }

                CenterChatHistoryAnswer.newBuilder()
                    .setResponse(
                        ChatHistoryResp.newBuilder()
                            .setCode(roomHist.code)
                            .setMessage(roomHist.message)
                            .setChannel(ChatChannel.ChatChannelRoom)
                            .setRoomId(route.roomId)
                            .addAllMessages(roomHist.messagesList),
                    )
                    .build()
            }

            ChatChannel.ChatChannelPrivate -> {
                val resolvedPeer = when {
                    req.targetPlayerId > 0L -> state.resolvePlayerById(req.targetPlayerId)
                        ?: req.targetUsername.trim().takeIf { it.isNotEmpty() }?.let { state.resolvePlayerByName(it) }
                    req.targetUsername.trim().isNotEmpty() -> state.resolvePlayerByName(req.targetUsername.trim())
                    else -> null
                }
                val peerPlayerId = resolvedPeer?.first ?: req.targetPlayerId
                val peerName = resolvedPeer?.second ?: req.targetUsername.trim()
                if (peerName.isEmpty()) {
                    return CenterChatHistoryAnswer.newBuilder()
                        .setResponse(
                            ChatHistoryResp.newBuilder()
                                .setCode(ErrorCode.ErrInvalidParam)
                                .setMessage("请指定私聊对象")
                                .setChannel(ChatChannel.ChatChannelPrivate),
                        )
                        .build()
                }
                if (peerName == user.username || (peerPlayerId > 0L && peerPlayerId == user.playerId)) {
                    return CenterChatHistoryAnswer.newBuilder()
                        .setResponse(
                            ChatHistoryResp.newBuilder()
                                .setCode(ErrorCode.ErrCannotPrivateSelf)
                                .setMessage("不能查询与自己的私聊记录")
                                .setChannel(ChatChannel.ChatChannelPrivate),
                        )
                        .build()
                }

                val key = state.privateHistoryKey(user.username, peerName)
                val messages = state.loadPrivateHistory(key, limit)
                CenterChatHistoryAnswer.newBuilder()
                    .setResponse(
                        ChatHistoryResp.newBuilder()
                            .setCode(ErrorCode.ErrOk)
                            .setChannel(ChatChannel.ChatChannelPrivate)
                            .setTargetPlayerId(peerPlayerId)
                            .setTargetUsername(peerName)
                            .addAllMessages(messages),
                    )
                    .build()
            }

            else -> CenterChatHistoryAnswer.newBuilder()
                .setResponse(ChatHistoryResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("未知聊天频道"))
                .build()
        }
    }
}
