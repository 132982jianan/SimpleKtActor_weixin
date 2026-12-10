package chat.server.modules.room.rpc

import chat.common.actor.ActorManagerService
import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.proto.ErrorCode
import chat.rpc.proto.ChatCreateRoomAnswer
import chat.rpc.proto.ChatCreateRoomAsk
import chat.rpc.proto.ChatJoinRoomAnswer
import chat.rpc.proto.ChatJoinRoomAsk
import chat.rpc.proto.ChatLeaveRoomAnswer
import chat.rpc.proto.ChatLeaveRoomAsk
import chat.rpc.proto.ChatRoomHistoryAnswer
import chat.rpc.proto.ChatRoomHistoryAsk
import chat.rpc.proto.ChatRoomRpcServiceGrpcKt
import chat.rpc.proto.ChatRoomSendAnswer
import chat.rpc.proto.ChatRoomSendAsk
import chat.server.modules.room.model.ChatRoomActorId

/**
 * Chat 房间服内部 gRPC 服务实现：按 roomId 路由至对应 ChatRoomActor 串行处理。
 */
object ChatRoomRpcServiceImpl : ChatRoomRpcServiceGrpcKt.ChatRoomRpcServiceCoroutineImplBase(), IService {
    private val actorManagerService: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）创建自定义群聊并初始化群主成员。
     */
    override suspend fun createRoom(request: ChatCreateRoomAsk): ChatCreateRoomAnswer {
        val answer: ChatCreateRoomAnswer? = actorManagerService.callProto(ChatRoomActorId(request.roomId), request)
        if (answer != null) {
            return answer
        }
        return ChatCreateRoomAnswer.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("房间服不可用").build()
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）路由玩家加入房间请求至目标 ChatRoomActor。
     */
    override suspend fun joinRoom(request: ChatJoinRoomAsk): ChatJoinRoomAnswer {
        val answer: ChatJoinRoomAnswer? = actorManagerService.callProto(ChatRoomActorId(request.roomId), request)
        if (answer != null) {
            return answer
        }
        return ChatJoinRoomAnswer.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("目标房间不存在或已解散").build()
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）路由玩家离开房间请求至目标 ChatRoomActor。
     */
    override suspend fun leaveRoom(request: ChatLeaveRoomAsk): ChatLeaveRoomAnswer {
        val answer: ChatLeaveRoomAnswer? = actorManagerService.callProto(ChatRoomActorId(request.roomId), request)
        if (answer != null) {
            return answer
        }
        return ChatLeaveRoomAnswer.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("房间不存在").build()
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）路由群聊消息发送与广播请求至目标 ChatRoomActor。
     */
    override suspend fun sendMessage(request: ChatRoomSendAsk): ChatRoomSendAnswer {
        val answer: ChatRoomSendAnswer? = actorManagerService.callProto(ChatRoomActorId(request.roomId), request)
        if (answer != null) {
            return answer
        }
        return ChatRoomSendAnswer.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("目标房间不存在").build()
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor）路由房间历史消息查询请求至目标 ChatRoomActor。
     */
    override suspend fun getHistory(request: ChatRoomHistoryAsk): ChatRoomHistoryAnswer {
        val answer: ChatRoomHistoryAnswer? = actorManagerService.callProto(ChatRoomActorId(request.roomId), request)
        if (answer != null) {
            return answer
        }
        return ChatRoomHistoryAnswer.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("房间不存在").build()
    }
}
