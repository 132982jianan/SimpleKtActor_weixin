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
    private val actorManager: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    override suspend fun ensureRoom(request: ChatCreateRoomAsk): ChatCreateRoomAnswer =
        actorManager.callProto(ChatRoomActorId(request.roomId), request)
            ?: ChatCreateRoomAnswer.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("房间服不可用").build()

    override suspend fun createRoom(request: ChatCreateRoomAsk): ChatCreateRoomAnswer =
        actorManager.callProto(ChatRoomActorId(request.roomId), request)
            ?: ChatCreateRoomAnswer.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("房间服不可用").build()

    override suspend fun joinRoom(request: ChatJoinRoomAsk): ChatJoinRoomAnswer =
        actorManager.callProto(ChatRoomActorId(request.roomId), request)
            ?: ChatJoinRoomAnswer.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("目标房间不存在或已解散").build()

    override suspend fun leaveRoom(request: ChatLeaveRoomAsk): ChatLeaveRoomAnswer =
        actorManager.callProto(ChatRoomActorId(request.roomId), request)
            ?: ChatLeaveRoomAnswer.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("房间不存在").build()

    override suspend fun sendMessage(request: ChatRoomSendAsk): ChatRoomSendAnswer =
        actorManager.callProto(ChatRoomActorId(request.roomId), request)
            ?: ChatRoomSendAnswer.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("目标房间不存在").build()

    override suspend fun getHistory(request: ChatRoomHistoryAsk): ChatRoomHistoryAnswer =
        actorManager.callProto(ChatRoomActorId(request.roomId), request)
            ?: ChatRoomHistoryAnswer.newBuilder().setCode(ErrorCode.ErrRoomNotFound).setMessage("房间不存在").build()
}
