package chat.center.modules.actorHandler

import chat.center.modules.center.CenterService
import chat.center.modules.center.model.CenterActorId
import chat.center.modules.center.model.CenterActorState
import chat.common.actor.Actor
import chat.common.actor.ActorManagerService
import chat.common.service.IActorHandler
import chat.common.service.SingletonFactory
import chat.rpc.proto.ActorShutdownAnswer
import chat.rpc.proto.ActorShutdownAsk
import chat.rpc.proto.CenterChatHistoryAnswer
import chat.rpc.proto.CenterChatHistoryAsk
import chat.rpc.proto.CenterChatNodeOfflineAnswer
import chat.rpc.proto.CenterChatNodeOfflineAsk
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
import chat.rpc.proto.CenterGameOfflineAnswer
import chat.rpc.proto.CenterGameOfflineAsk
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
import chat.rpc.proto.CenterSessionDisconnectedAnswer
import chat.rpc.proto.CenterSessionDisconnectedAsk
import chat.rpc.proto.CenterSnapshotAnswer
import chat.rpc.proto.CenterSnapshotAsk

/*
 功能：CenterActor 的消息注册入口（全局唯一状态机，对齐 SimpleKtActor modules/actorHandler）。
 */
class CenterActorHandler : IActorHandler {
    private val centerService: CenterService
        get() = SingletonFactory.getInst(CenterService::class.java)

    private val actorManagerService: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    override fun registerHandlers() {
        actorManagerService.serve<CenterActorId, CenterActorState> {

            /*******************在线与顶号仲裁*******************/

            protoRequestSpawn<CenterLoginAsk, CenterLoginAnswer> { actor, _ ->
                centerService.handleLogin(ensureState(actor), this)
            }

            protoRequestSpawn<CenterLogoutAsk, CenterLogoutAnswer> { actor, _ ->
                centerService.handleLogout(ensureState(actor), this)
            }

            protoRequestSpawn<CenterSessionDisconnectedAsk, CenterSessionDisconnectedAnswer> { actor, _ ->
                centerService.handleSessionDisconnected(ensureState(actor), this)
            }

            protoRequestSpawn<CenterGameOfflineAsk, CenterGameOfflineAnswer> { actor, _ ->
                centerService.handleGameOffline(ensureState(actor), this)
            }

            protoRequestSpawn<CenterChatNodeOfflineAsk, CenterChatNodeOfflineAnswer> { actor, _ ->
                centerService.handleChatNodeOffline(ensureState(actor), this)
            }

            /*******************全局房间路由与群管理*******************/

            protoRequestSpawn<CenterRoomListAsk, CenterRoomListAnswer> { actor, _ ->
                centerService.handleRoomList(ensureState(actor), this)
            }

            protoRequestSpawn<CenterRoomCreateAsk, CenterRoomCreateAnswer> { actor, _ ->
                centerService.handleRoomCreate(ensureState(actor), this)
            }

            protoRequestSpawn<CenterRoomJoinAsk, CenterRoomJoinAnswer> { actor, _ ->
                centerService.handleRoomJoin(ensureState(actor), this)
            }

            protoRequestSpawn<CenterRoomLeaveAsk, CenterRoomLeaveAnswer> { actor, _ ->
                centerService.handleRoomLeave(ensureState(actor), this)
            }

            protoRequestSpawn<CenterRoomMembersAsk, CenterRoomMembersAnswer> { actor, _ ->
                centerService.handleRoomMembers(ensureState(actor), this)
            }

            protoRequestSpawn<CenterRoomSetRoleAsk, CenterRoomSetRoleAnswer> { actor, _ ->
                centerService.handleRoomSetRole(ensureState(actor), this)
            }

            protoRequestSpawn<CenterRoomKickAsk, CenterRoomKickAnswer> { actor, _ ->
                centerService.handleRoomKick(ensureState(actor), this)
            }

            protoRequestSpawn<CenterRoomUpdateNoticeAsk, CenterRoomUpdateNoticeAnswer> { actor, _ ->
                centerService.handleRoomUpdateNotice(ensureState(actor), this)
            }

            /*******************群聊路由与私聊*******************/

            protoRequestSpawn<CenterChatSendAsk, CenterChatSendAnswer> { actor, _ ->
                centerService.handleChatSend(ensureState(actor), this)
            }

            protoRequestSpawn<CenterChatHistoryAsk, CenterChatHistoryAnswer> { actor, _ ->
                centerService.handleChatHistory(ensureState(actor), this)
            }

            /*******************好友与分组*******************/

            protoRequestSpawn<CenterFriendDataAsk, CenterFriendDataAnswer> { actor, _ ->
                centerService.handleFriendData(ensureState(actor), this)
            }

            protoRequestSpawn<CenterFriendApplyAsk, CenterFriendApplyAnswer> { actor, _ ->
                centerService.handleFriendApply(ensureState(actor), this)
            }

            protoRequestSpawn<CenterFriendHandleApplyAsk, CenterFriendHandleApplyAnswer> { actor, _ ->
                centerService.handleFriendHandleApply(ensureState(actor), this)
            }

            protoRequestSpawn<CenterFriendDeleteAsk, CenterFriendDeleteAnswer> { actor, _ ->
                centerService.handleFriendDelete(ensureState(actor), this)
            }

            protoRequestSpawn<CenterFriendGroupCreateAsk, CenterFriendGroupCreateAnswer> { actor, _ ->
                centerService.handleFriendGroupCreate(ensureState(actor), this)
            }

            protoRequestSpawn<CenterFriendGroupRenameAsk, CenterFriendGroupRenameAnswer> { actor, _ ->
                centerService.handleFriendGroupRename(ensureState(actor), this)
            }

            protoRequestSpawn<CenterFriendGroupDeleteAsk, CenterFriendGroupDeleteAnswer> { actor, _ ->
                centerService.handleFriendGroupDelete(ensureState(actor), this)
            }

            protoRequestSpawn<CenterFriendMoveGroupAsk, CenterFriendMoveGroupAnswer> { actor, _ ->
                centerService.handleFriendMoveGroup(ensureState(actor), this)
            }

            /*******************好友朋友圈*******************/

            protoRequestSpawn<CenterMomentFeedAsk, CenterMomentFeedAnswer> { actor, _ ->
                centerService.handleMomentFeed(ensureState(actor), this)
            }

            protoRequestSpawn<CenterMomentPublishAsk, CenterMomentPublishAnswer> { actor, _ ->
                centerService.handleMomentPublish(ensureState(actor), this)
            }

            protoRequestSpawn<CenterMomentLikeAsk, CenterMomentLikeAnswer> { actor, _ ->
                centerService.handleMomentLike(ensureState(actor), this)
            }

            protoRequestSpawn<CenterMomentCommentAsk, CenterMomentCommentAnswer> { actor, _ ->
                centerService.handleMomentComment(ensureState(actor), this)
            }

            protoRequestSpawn<CenterMomentDeleteAsk, CenterMomentDeleteAnswer> { actor, _ ->
                centerService.handleMomentDelete(ensureState(actor), this)
            }

            /*******************诊断与生命周期*******************/

            protoRequestSpawn<CenterSnapshotAsk, CenterSnapshotAnswer> { actor, _ ->
                centerService.buildSnapshot(ensureState(actor))
            }

            protoRequest<ActorShutdownAsk, ActorShutdownAnswer> { actor ->
                actor.close()
                ActorShutdownAnswer.newBuilder().setOk(true).build()
            }
        }
    }

    override suspend fun onShutdown() {
        actorManagerService.finalizeProto(CenterActorId::class, ActorShutdownAsk.getDefaultInstance())
    }

    private fun ensureState(actor: Actor<CenterActorId, CenterActorState>): CenterActorState {
        if (!actor.hasState()) {
            actor.state = CenterActorState()
        }
        return actor.state
    }
}
