package chat.center.modules.center.rpc

import chat.center.modules.center.model.CenterActorId
import chat.common.actor.ActorManagerService
import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.rpc.proto.CenterChatHistoryAnswer
import chat.rpc.proto.CenterChatHistoryAsk
import chat.rpc.proto.CenterChatSendAnswer
import chat.rpc.proto.CenterChatSendAsk
import chat.rpc.proto.CenterFriendApplyAnswer
import chat.rpc.proto.CenterFriendApplyAsk
import chat.rpc.proto.CenterFriendDataAnswer
import chat.rpc.proto.CenterFriendDataAsk
import chat.rpc.proto.CenterFriendDeleteAnswer
import chat.rpc.proto.CenterFriendDeleteAsk
import chat.rpc.proto.CenterFriendGroupCreateAnswer
import chat.rpc.proto.CenterFriendGroupCreateAsk
import chat.rpc.proto.CenterFriendGroupDeleteAnswer
import chat.rpc.proto.CenterFriendGroupDeleteAsk
import chat.rpc.proto.CenterFriendGroupRenameAnswer
import chat.rpc.proto.CenterFriendGroupRenameAsk
import chat.rpc.proto.CenterFriendHandleApplyAnswer
import chat.rpc.proto.CenterFriendHandleApplyAsk
import chat.rpc.proto.CenterFriendMoveGroupAnswer
import chat.rpc.proto.CenterFriendMoveGroupAsk
import chat.rpc.proto.CenterLoginAnswer
import chat.rpc.proto.CenterLoginAsk
import chat.rpc.proto.CenterLogoutAnswer
import chat.rpc.proto.CenterLogoutAsk
import chat.rpc.proto.CenterMomentCommentAnswer
import chat.rpc.proto.CenterMomentCommentAsk
import chat.rpc.proto.CenterMomentDeleteAnswer
import chat.rpc.proto.CenterMomentDeleteAsk
import chat.rpc.proto.CenterMomentFeedAnswer
import chat.rpc.proto.CenterMomentFeedAsk
import chat.rpc.proto.CenterMomentLikeAnswer
import chat.rpc.proto.CenterMomentLikeAsk
import chat.rpc.proto.CenterMomentPublishAnswer
import chat.rpc.proto.CenterMomentPublishAsk
import chat.rpc.proto.CenterRoomCreateAnswer
import chat.rpc.proto.CenterRoomCreateAsk
import chat.rpc.proto.CenterRoomJoinAnswer
import chat.rpc.proto.CenterRoomJoinAsk
import chat.rpc.proto.CenterRoomKickAnswer
import chat.rpc.proto.CenterRoomKickAsk
import chat.rpc.proto.CenterRoomLeaveAnswer
import chat.rpc.proto.CenterRoomLeaveAsk
import chat.rpc.proto.CenterRoomListAnswer
import chat.rpc.proto.CenterRoomListAsk
import chat.rpc.proto.CenterRoomMembersAnswer
import chat.rpc.proto.CenterRoomMembersAsk
import chat.rpc.proto.CenterRoomSetRoleAnswer
import chat.rpc.proto.CenterRoomSetRoleAsk
import chat.rpc.proto.CenterRoomUpdateNoticeAnswer
import chat.rpc.proto.CenterRoomUpdateNoticeAsk
import chat.rpc.proto.CenterRpcServiceGrpcKt
import chat.rpc.proto.CenterSessionDisconnectedAnswer
import chat.rpc.proto.CenterSessionDisconnectedAsk

/**
 * Center 全局单点 gRPC 服务实现：每个 Unary RPC 均投递给 CenterActor 串行执行。
 */
object CenterRpcServiceImpl : CenterRpcServiceGrpcKt.CenterRpcServiceCoroutineImplBase(), IService {
    private val actorManager: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    override suspend fun login(request: CenterLoginAsk): CenterLoginAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun logout(request: CenterLogoutAsk): CenterLogoutAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun sessionDisconnected(request: CenterSessionDisconnectedAsk): CenterSessionDisconnectedAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun roomList(request: CenterRoomListAsk): CenterRoomListAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun roomCreate(request: CenterRoomCreateAsk): CenterRoomCreateAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun roomJoin(request: CenterRoomJoinAsk): CenterRoomJoinAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun roomLeave(request: CenterRoomLeaveAsk): CenterRoomLeaveAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun roomMembers(request: CenterRoomMembersAsk): CenterRoomMembersAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun roomSetRole(request: CenterRoomSetRoleAsk): CenterRoomSetRoleAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun roomKick(request: CenterRoomKickAsk): CenterRoomKickAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun roomUpdateNotice(request: CenterRoomUpdateNoticeAsk): CenterRoomUpdateNoticeAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun chatSend(request: CenterChatSendAsk): CenterChatSendAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun chatHistory(request: CenterChatHistoryAsk): CenterChatHistoryAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun friendData(request: CenterFriendDataAsk): CenterFriendDataAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun friendApply(request: CenterFriendApplyAsk): CenterFriendApplyAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun friendHandleApply(request: CenterFriendHandleApplyAsk): CenterFriendHandleApplyAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun friendDelete(request: CenterFriendDeleteAsk): CenterFriendDeleteAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun friendGroupCreate(request: CenterFriendGroupCreateAsk): CenterFriendGroupCreateAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun friendGroupRename(request: CenterFriendGroupRenameAsk): CenterFriendGroupRenameAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun friendGroupDelete(request: CenterFriendGroupDeleteAsk): CenterFriendGroupDeleteAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun friendMoveGroup(request: CenterFriendMoveGroupAsk): CenterFriendMoveGroupAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun momentFeed(request: CenterMomentFeedAsk): CenterMomentFeedAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun momentPublish(request: CenterMomentPublishAsk): CenterMomentPublishAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun momentLike(request: CenterMomentLikeAsk): CenterMomentLikeAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun momentComment(request: CenterMomentCommentAsk): CenterMomentCommentAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))

    override suspend fun momentDelete(request: CenterMomentDeleteAsk): CenterMomentDeleteAnswer =
        checkNotNull(actorManager.callProto(CenterActorId, request))
}
