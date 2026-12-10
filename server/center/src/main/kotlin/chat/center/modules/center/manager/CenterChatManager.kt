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

    /*
     功能：（Game.PlayerActor -> Center.CenterActor -> Chat.ChatRoomActor/Game.SessionActor）处理群聊路由转发或一对一私聊持久化与实时推送。
     */
    suspend fun handleChatSend(state: CenterActorState, ask: CenterChatSendAsk): CenterChatSendAnswer {
        // 1. 校验发送者登录态及消息文本非空与长度上限
        val globalConfig = GlobalConfigModule.global
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterChatSendAnswer.newBuilder()
                .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val chatSendReq = ask.request
        val content = chatSendReq.content.trim()
        if (content.isEmpty() || content.length > globalConfig.maxMessageLen) {
            return CenterChatSendAnswer.newBuilder()
                .setResponse(
                    ChatSendResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("消息内容不能为空且不能超过 ${globalConfig.maxMessageLen} 个字符"),
                )
                .build()
        }

        // 2. 按聊天频道分流处理：群聊路由转发至对应 Chat 节点，私聊在 Center 持久化并推送双方
        return when (chatSendReq.channel) {
            ChatChannel.ChatChannelRoom -> {
                // 2.1 校验群聊存在性、发送者已进群状态并解析健康 Chat 节点
                val roomRoute = state.roomId2RoomRouteMap[chatSendReq.roomId]
                if (roomRoute == null) {
                    return CenterChatSendAnswer.newBuilder()
                        .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("目标群聊不存在"))
                        .build()
                }

                if (!roomRoute.onlineMemberIdSet.contains(onlinePlayer.playerId)) {
                    return CenterChatSendAnswer.newBuilder()
                        .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ErrNotInRoom).setMessage("请先加入群聊后再发言"))
                        .build()
                }

                val chatNodeId = state.resolveChatNodeId(roomRoute)
                if (chatNodeId == null) {
                    return CenterChatSendAnswer.newBuilder()
                        .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("房间服暂不可用"))
                        .build()
                }

                // 2.2 转发至目标 Chat 节点广播与落库，并返回发送回执
                val chatRoomSendAnswer = Cluster.callChat(chatNodeId) { stub ->
                    stub.sendMessage(
                        ChatRoomSendAsk.newBuilder()
                            .setRoomId(roomRoute.roomId)
                            .setSenderPlayerId(onlinePlayer.playerId)
                            .setSenderName(onlinePlayer.username)
                            .setContent(content)
                            .build(),
                    )
                }
                if (chatRoomSendAnswer == null) {
                    return CenterChatSendAnswer.newBuilder()
                        .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("房间服暂不可用"))
                        .build()
                }
                val respBuilder = ChatSendResp.newBuilder()
                    .setCode(chatRoomSendAnswer.code)
                    .setMessage(chatRoomSendAnswer.message)
                if (chatRoomSendAnswer.hasChatMessage()) {
                    respBuilder.setChatMessage(chatRoomSendAnswer.chatMessage)
                }
                CenterChatSendAnswer.newBuilder()
                    .setResponse(respBuilder)
                    .build()
            }

            ChatChannel.ChatChannelPrivate -> {
                // 2.1 解析私聊目标玩家身份（支持离线消息）并禁止给自己发私聊
                val targetName = chatSendReq.targetUsername.trim()
                var resolvedTarget: Pair<Long, String>? = null
                if (chatSendReq.targetPlayerId > 0L) {
                    resolvedTarget = state.resolvePlayerById(chatSendReq.targetPlayerId)
                    if (resolvedTarget == null && targetName.isNotEmpty()) {
                        resolvedTarget = state.resolvePlayerByName(targetName)
                    }
                } else if (targetName.isNotEmpty()) {
                    resolvedTarget = state.resolvePlayerByName(targetName)
                }
                if (resolvedTarget == null) {
                    return CenterChatSendAnswer.newBuilder()
                        .setResponse(
                            ChatSendResp.newBuilder()
                                .setCode(ErrorCode.ErrTargetPlayerOffline)
                                .setMessage("私聊对象不存在"),
                        )
                        .build()
                }

                val (targetPlayerId, targetUsername) = resolvedTarget
                if (targetPlayerId == onlinePlayer.playerId || targetUsername == onlinePlayer.username) {
                    return CenterChatSendAnswer.newBuilder()
                        .setResponse(
                            ChatSendResp.newBuilder()
                                .setCode(ErrorCode.ErrCannotPrivateSelf)
                                .setMessage("不能给自己发送私聊消息"),
                        )
                        .build()
                }

                // 2.2 生成全局唯一私聊消息，写入内存滑动窗口并持久化至 MongoDB
                val chatMessage = ChatMessage.newBuilder()
                    .setMessageId(state.allocatePrivateMessageId())
                    .setChannel(ChatChannel.ChatChannelPrivate)
                    .setMessageType(ChatMessageType.ChatMessageText)
                    .setRoomId(0L)
                    .setSenderPlayerId(onlinePlayer.playerId)
                    .setSenderName(onlinePlayer.username)
                    .setTargetPlayerId(targetPlayerId)
                    .setTargetUsername(targetUsername)
                    .setContent(content)
                    .setTimestamp(System.currentTimeMillis())
                    .build()
                val historyKey = state.privateHistoryKey(onlinePlayer.username, targetUsername)
                state.appendPrivateHistory(historyKey, chatMessage)

                // 2.3 实时推送给发送者与在线接收方，并返回发送成功回执
                val recipientOnlinePlayers = mutableListOf(onlinePlayer)
                val targetOnlinePlayer = state.playerId2OnlinePlayerMap[targetPlayerId]
                if (targetOnlinePlayer != null) {
                    recipientOnlinePlayers.add(targetOnlinePlayer)
                }
                val chatMessagePush = ChatMessagePush.newBuilder().setChatMessage(chatMessage).build()
                state.broadcastToPlayers(recipientOnlinePlayers, MsgId.MsgChatMessagePush, chatMessagePush)

                CenterChatSendAnswer.newBuilder()
                    .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ErrOk).setChatMessage(chatMessage))
                    .build()
            }

            else -> CenterChatSendAnswer.newBuilder()
                .setResponse(ChatSendResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("未知聊天频道类型"))
                .build()
        }
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor -> Chat.ChatRoomActor/MongoDB）拉取群聊或一对一私聊最近历史消息记录。
     */
    suspend fun handleChatHistory(state: CenterActorState, ask: CenterChatHistoryAsk): CenterChatHistoryAnswer {
        // 1. 校验玩家登录态并规范化历史消息查询条数上限
        val globalConfig = GlobalConfigModule.global
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterChatHistoryAnswer.newBuilder()
                .setResponse(ChatHistoryResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val chatHistoryReq = ask.request
        val limit = if (chatHistoryReq.limit in 1..globalConfig.maxHistorySize) {
            chatHistoryReq.limit
        } else {
            globalConfig.maxHistorySize
        }

        // 2. 按频道分流查询：群聊转发至承载 Chat 节点拉取，私聊从 Center 缓存/MongoDB 加载
        return when (chatHistoryReq.channel) {
            ChatChannel.ChatChannelRoom -> {
                // 2.1 校验群聊存在性、成员在线态并解析承载 Chat 节点
                val roomRoute = state.roomId2RoomRouteMap[chatHistoryReq.roomId]
                if (roomRoute == null) {
                    return CenterChatHistoryAnswer.newBuilder()
                        .setResponse(
                            ChatHistoryResp.newBuilder()
                                .setCode(ErrorCode.ErrRoomNotFound)
                                .setMessage("群聊不存在")
                                .setChannel(ChatChannel.ChatChannelRoom)
                                .setRoomId(chatHistoryReq.roomId),
                        )
                        .build()
                }

                if (!roomRoute.onlineMemberIdSet.contains(onlinePlayer.playerId)) {
                    return CenterChatHistoryAnswer.newBuilder()
                        .setResponse(
                            ChatHistoryResp.newBuilder()
                                .setCode(ErrorCode.ErrNotInRoom)
                                .setMessage("请先加入该群聊")
                                .setChannel(ChatChannel.ChatChannelRoom)
                                .setRoomId(roomRoute.roomId),
                        )
                        .build()
                }

                val chatNodeId = state.resolveChatNodeId(roomRoute)
                if (chatNodeId == null) {
                    return CenterChatHistoryAnswer.newBuilder()
                        .setResponse(
                            ChatHistoryResp.newBuilder()
                                .setCode(ErrorCode.ErrServerUnavailable)
                                .setMessage("房间服暂不可用")
                                .setChannel(ChatChannel.ChatChannelRoom)
                                .setRoomId(roomRoute.roomId),
                        )
                        .build()
                }

                // 2.2 调用 Chat 节点拉取该群最近历史消息并返回
                val chatRoomHistoryAnswer = Cluster.callChat(chatNodeId) { stub ->
                    stub.getHistory(
                        ChatRoomHistoryAsk.newBuilder()
                            .setRoomId(roomRoute.roomId)
                            .setRequesterPlayerId(onlinePlayer.playerId)
                            .setLimit(limit)
                            .build(),
                    )
                }
                if (chatRoomHistoryAnswer == null) {
                    return CenterChatHistoryAnswer.newBuilder()
                        .setResponse(
                            ChatHistoryResp.newBuilder()
                                .setCode(ErrorCode.ErrServerUnavailable)
                                .setMessage("房间服暂不可用")
                                .setChannel(ChatChannel.ChatChannelRoom)
                                .setRoomId(roomRoute.roomId),
                        )
                        .build()
                }

                CenterChatHistoryAnswer.newBuilder()
                    .setResponse(
                        ChatHistoryResp.newBuilder()
                            .setCode(chatRoomHistoryAnswer.code)
                            .setMessage(chatRoomHistoryAnswer.message)
                            .setChannel(ChatChannel.ChatChannelRoom)
                            .setRoomId(roomRoute.roomId)
                            .addAllMessages(chatRoomHistoryAnswer.messagesList),
                    )
                    .build()
            }

            ChatChannel.ChatChannelPrivate -> {
                // 2.1 解析私聊对端玩家身份并校验合法性（不能为空且不能为自己）
                val targetName = chatHistoryReq.targetUsername.trim()
                var resolvedPeer: Pair<Long, String>? = null
                if (chatHistoryReq.targetPlayerId > 0L) {
                    resolvedPeer = state.resolvePlayerById(chatHistoryReq.targetPlayerId)
                    if (resolvedPeer == null && targetName.isNotEmpty()) {
                        resolvedPeer = state.resolvePlayerByName(targetName)
                    }
                } else if (targetName.isNotEmpty()) {
                    resolvedPeer = state.resolvePlayerByName(targetName)
                }
                val peerPlayerId = resolvedPeer?.first ?: chatHistoryReq.targetPlayerId
                val peerName = resolvedPeer?.second ?: targetName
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
                if (peerName == onlinePlayer.username || (peerPlayerId > 0L && peerPlayerId == onlinePlayer.playerId)) {
                    return CenterChatHistoryAnswer.newBuilder()
                        .setResponse(
                            ChatHistoryResp.newBuilder()
                                .setCode(ErrorCode.ErrCannotPrivateSelf)
                                .setMessage("不能查询与自己的私聊记录")
                                .setChannel(ChatChannel.ChatChannelPrivate),
                        )
                        .build()
                }

                // 2.2 按稳定私聊会话键加载最近历史记录并返回
                val historyKey = state.privateHistoryKey(onlinePlayer.username, peerName)
                val messages = state.loadPrivateHistory(historyKey, limit)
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
