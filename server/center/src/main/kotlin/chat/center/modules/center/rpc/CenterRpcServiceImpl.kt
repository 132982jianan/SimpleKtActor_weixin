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
    private val actorManagerService: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发玩家上线与顶号校验请求。
     */
    override suspend fun login(request: CenterLoginAsk): CenterLoginAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发玩家主动退出登录请求。
     */
    override suspend fun logout(request: CenterLogoutAsk): CenterLogoutAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发会话断连通知。
     */
    override suspend fun sessionDisconnected(request: CenterSessionDisconnectedAsk): CenterSessionDisconnectedAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发全服群聊列表查询请求。
     */
    override suspend fun roomList(request: CenterRoomListAsk): CenterRoomListAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发创建自定义群聊请求。
     */
    override suspend fun roomCreate(request: CenterRoomCreateAsk): CenterRoomCreateAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发加入群聊请求。
     */
    override suspend fun roomJoin(request: CenterRoomJoinAsk): CenterRoomJoinAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发退出自定义群聊请求。
     */
    override suspend fun roomLeave(request: CenterRoomLeaveAsk): CenterRoomLeaveAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发群成员与群公告查询请求。
     */
    override suspend fun roomMembers(request: CenterRoomMembersAsk): CenterRoomMembersAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发群主设置或取消管理员请求。
     */
    override suspend fun roomSetRole(request: CenterRoomSetRoleAsk): CenterRoomSetRoleAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发移出群成员请求。
     */
    override suspend fun roomKick(request: CenterRoomKickAsk): CenterRoomKickAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发更新群公告请求。
     */
    override suspend fun roomUpdateNotice(request: CenterRoomUpdateNoticeAsk): CenterRoomUpdateNoticeAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发群聊或一对一私聊发送请求。
     */
    override suspend fun chatSend(request: CenterChatSendAsk): CenterChatSendAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发群聊或私聊历史记录查询请求。
     */
    override suspend fun chatHistory(request: CenterChatHistoryAsk): CenterChatHistoryAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发好友列表、分组与申请查询请求。
     */
    override suspend fun friendData(request: CenterFriendDataAsk): CenterFriendDataAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发发起好友申请请求。
     */
    override suspend fun friendApply(request: CenterFriendApplyAsk): CenterFriendApplyAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发审批好友申请请求。
     */
    override suspend fun friendHandleApply(request: CenterFriendHandleApplyAsk): CenterFriendHandleApplyAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发双向删除好友请求。
     */
    override suspend fun friendDelete(request: CenterFriendDeleteAsk): CenterFriendDeleteAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发创建自定义好友分组请求。
     */
    override suspend fun friendGroupCreate(request: CenterFriendGroupCreateAsk): CenterFriendGroupCreateAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发重命名好友分组请求。
     */
    override suspend fun friendGroupRename(request: CenterFriendGroupRenameAsk): CenterFriendGroupRenameAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发删除好友分组请求。
     */
    override suspend fun friendGroupDelete(request: CenterFriendGroupDeleteAsk): CenterFriendGroupDeleteAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发移动好友分组请求。
     */
    override suspend fun friendMoveGroup(request: CenterFriendMoveGroupAsk): CenterFriendMoveGroupAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发拉取好友朋友圈时间线请求。
     */
    override suspend fun momentFeed(request: CenterMomentFeedAsk): CenterMomentFeedAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发发布纯文字朋友圈动态请求。
     */
    override suspend fun momentPublish(request: CenterMomentPublishAsk): CenterMomentPublishAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发朋友圈点赞或取消点赞请求。
     */
    override suspend fun momentLike(request: CenterMomentLikeAsk): CenterMomentLikeAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发朋友圈文字评论请求。
     */
    override suspend fun momentComment(request: CenterMomentCommentAsk): CenterMomentCommentAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发删除本人朋友圈动态请求。
     */
    override suspend fun momentDelete(request: CenterMomentDeleteAsk): CenterMomentDeleteAnswer {
        return checkNotNull(actorManagerService.callProto(CenterActorId, request))
    }
}
