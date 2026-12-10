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
    private val chatRoomManager: ChatRoomManager
        get() = SingletonFactory.getInst(ChatRoomManager::class.java)

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）初始化群聊房间状态并从 MongoDB 恢复历史记录。
     */
    suspend fun handleCreateRoom(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatCreateRoomAsk,
    ): ChatCreateRoomAnswer {
        return chatRoomManager.handleCreateRoom(actor, ask)
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）处理玩家加入房间并广播进群系统事件。
     */
    suspend fun handleJoinRoom(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatJoinRoomAsk,
    ): ChatJoinRoomAnswer {
        return chatRoomManager.handleJoinRoom(actor, ask)
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）处理玩家主动退出或断线离开房间并广播离群事件。
     */
    suspend fun handleLeaveRoom(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatLeaveRoomAsk,
    ): ChatLeaveRoomAnswer {
        return chatRoomManager.handleLeaveRoom(actor, ask)
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）处理群聊消息持久化与房间内全员广播。
     */
    suspend fun handleSendMessage(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatRoomSendAsk,
    ): ChatRoomSendAnswer {
        return chatRoomManager.handleSendMessage(actor, ask)
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）读取房间内存中保留的最近历史消息。
     */
    suspend fun handleGetHistory(
        actor: Actor<ChatRoomActorId, ChatRoomActorState>,
        ask: ChatRoomHistoryAsk,
    ): ChatRoomHistoryAnswer {
        return chatRoomManager.handleGetHistory(actor, ask)
    }
}
