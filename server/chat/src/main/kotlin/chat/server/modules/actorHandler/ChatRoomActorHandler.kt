package chat.server.modules.actorHandler

import chat.common.actor.ActorManagerService
import chat.common.service.IActorHandler
import chat.common.service.SingletonFactory
import chat.rpc.proto.ActorShutdownAnswer
import chat.rpc.proto.ActorShutdownAsk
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
import chat.server.modules.room.ChatRoomService
import chat.server.modules.room.model.ChatRoomActorId
import chat.server.modules.room.model.ChatRoomActorState

/*
 功能：ChatRoomActor 的消息注册入口（每间聊天室独立一个 Actor，对齐 SimpleKtActor Room 分层）。
 */
class ChatRoomActorHandler : IActorHandler {
    private val chatRoomService: ChatRoomService
        get() = SingletonFactory.getInst(ChatRoomService::class.java)

    private val actorManagerService: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    override fun registerHandlers() {
        actorManagerService.serve<ChatRoomActorId, ChatRoomActorState> {

            /*******************房间生命周期*******************/

            // 功能：（Center.CenterActor -> Chat.ChatRoomActor）创建房间或初始化常驻大厅。
            protoRequestSpawn<ChatCreateRoomAsk, ChatCreateRoomAnswer> { actor, _ ->
                chatRoomService.handleCreateRoom(actor, this)
            }

            // 功能：（Center.CenterActor -> Chat.ChatRoomActor）玩家加入房间（首次访问按需拉起 Actor 并从 MongoDB 恢复状态）。
            protoRequestSpawn<ChatJoinRoomAsk, ChatJoinRoomAnswer> { actor, _ ->
                chatRoomService.handleJoinRoom(actor, this)
            }

            // 功能：（Center.CenterActor -> Chat.ChatRoomActor）玩家退出或离线离开房间并广播成员变更。
            protoRequest<ChatLeaveRoomAsk, ChatLeaveRoomAnswer> { actor ->
                chatRoomService.handleLeaveRoom(actor, this)
            }

            /*******************房间群聊与历史*******************/

            // 功能：（Center.CenterActor -> Chat.ChatRoomActor）在房间内发送群聊消息并广播给在线成员（未挂载时自动按需恢复）。
            protoRequestSpawn<ChatRoomSendAsk, ChatRoomSendAnswer> { actor, _ ->
                chatRoomService.handleSendMessage(actor, this)
            }

            // 功能：（Center.CenterActor -> Chat.ChatRoomActor）拉取房间最近历史记录（未挂载时自动按需恢复）。
            protoRequestSpawn<ChatRoomHistoryAsk, ChatRoomHistoryAnswer> { actor, _ ->
                chatRoomService.handleGetHistory(actor, this)
            }

            /*******************停服清理*******************/

            // 功能：（ChatRoomActorHandler.onShutdown -> Chat.ChatRoomActor）停服时安全关闭房间 Actor。
            protoRequest<ActorShutdownAsk, ActorShutdownAnswer> { actor ->
                actor.close()
                ActorShutdownAnswer.newBuilder().setOk(true).build()
            }
        }
    }

    /*
     功能：Chat 节点停机时广播关闭全部 ChatRoomActor。
     */
    override suspend fun onShutdown() {
        actorManagerService.finalizeProto(ChatRoomActorId::class, ActorShutdownAsk.getDefaultInstance())
    }
}
