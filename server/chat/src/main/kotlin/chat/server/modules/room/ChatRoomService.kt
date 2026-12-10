package chat.server.modules.room

import chat.common.actor.Actor
import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.rpc.proto.ChatCreateRoomAnswer
import chat.rpc.proto.ChatCreateRoomAsk
import chat.rpc.proto.ChatJoinRoomAnswer
import chat.rpc.proto.ChatJoinRoomAsk
import chat.rpc.proto.ChatLeaveRoomAnswer
import chat.rpc.proto.ChatLeaveRoomAsk
import chat.rpc.proto.ChatRoomHistoryAnswer
import chat.rpc.proto.ChatRoomHistoryAsk
import chat.rpc.proto.ChatRoomSendAnswer
import chat.rpc.proto.ChatRoomSendAsk
import chat.server.modules.room.manager.ChatRoomManager
import chat.server.modules.room.model.ChatRoomActorId
import chat.server.modules.room.model.ChatRoomActorState

/**
 * 聊天房间领域服务对外唯一入口（SingletonFactory 注入 ChatRoomManager）。
 */
object ChatRoomService : IService {
    private val manager: ChatRoomManager
        get() = SingletonFactory.getInst(ChatRoomManager::class.java)

    suspend fun handleCreateRoom(actor: Actor<ChatRoomActorId, ChatRoomActorState>, ask: ChatCreateRoomAsk): ChatCreateRoomAnswer =
        manager.handleCreateRoom(actor, ask)

    suspend fun handleJoinRoom(actor: Actor<ChatRoomActorId, ChatRoomActorState>, ask: ChatJoinRoomAsk): ChatJoinRoomAnswer =
        manager.handleJoinRoom(actor, ask)

    suspend fun handleLeaveRoom(actor: Actor<ChatRoomActorId, ChatRoomActorState>, ask: ChatLeaveRoomAsk): ChatLeaveRoomAnswer =
        manager.handleLeaveRoom(actor, ask)

    suspend fun handleSendMessage(actor: Actor<ChatRoomActorId, ChatRoomActorState>, ask: ChatRoomSendAsk): ChatRoomSendAnswer =
        manager.handleSendMessage(actor, ask)

    fun handleGetHistory(actor: Actor<ChatRoomActorId, ChatRoomActorState>, ask: ChatRoomHistoryAsk): ChatRoomHistoryAnswer =
        manager.handleGetHistory(actor, ask)
}
