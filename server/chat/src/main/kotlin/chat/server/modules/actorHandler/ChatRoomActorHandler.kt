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

            // 功能：（Center -> Chat.ChatRoomActor）创建房间或初始化常驻大厅。
            protoRequestSpawn<ChatCreateRoomAsk, ChatCreateRoomAnswer> { actor, _ ->
                chatRoomService.handleCreateRoom(actor, this)
            }

            // 功能：（Center -> Chat.ChatRoomActor）玩家加入房间。
            protoRequest<ChatJoinRoomAsk, ChatJoinRoomAnswer> { actor ->
                chatRoomService.handleJoinRoom(actor, this)
            }

            // 功能：（Center -> Chat.ChatRoomActor）玩家退出房间（空自定义房自动销毁）。
            protoRequest<ChatLeaveRoomAsk, ChatLeaveRoomAnswer> { actor ->
                chatRoomService.handleLeaveRoom(actor, this)
            }

            /*******************房间群聊与历史*******************/

            // 功能：（Center -> Chat.ChatRoomActor）在房间内发送群聊消息并广播给成员。
            protoRequest<ChatRoomSendAsk, ChatRoomSendAnswer> { actor ->
                chatRoomService.handleSendMessage(actor, this)
            }

            // 功能：（Center -> Chat.ChatRoomActor）拉取房间最近历史记录。
            protoRequest<ChatRoomHistoryAsk, ChatRoomHistoryAnswer> { actor ->
                chatRoomService.handleGetHistory(actor, this)
            }

            /*******************停服清理*******************/

            protoRequest<ActorShutdownAsk, ActorShutdownAnswer> { actor ->
                actor.close()
                ActorShutdownAnswer.newBuilder().setOk(true).build()
            }
        }
    }

    override suspend fun onShutdown() {
        actorManagerService.finalizeProto(ChatRoomActorId::class, ActorShutdownAsk.getDefaultInstance())
    }
}
