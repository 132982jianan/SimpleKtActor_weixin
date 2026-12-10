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

    /*
     功能：注册 CenterActor 的全部内部消息与跨节点 RPC 处理器。
     */
    override fun registerHandlers() {
        actorManagerService.serve<CenterActorId, CenterActorState> {

            /*******************在线与顶号仲裁*******************/

            // 功能：（Game.PlayerActor -> CenterActor）玩家上线登记、顶号双踢仲裁与群聊/私聊会话恢复。
            protoRequestSpawn<CenterLoginAsk, CenterLoginAnswer> { actor, _ ->
                centerService.handleLogin(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）玩家主动退出登录并广播下线状态。
            protoRequestSpawn<CenterLogoutAsk, CenterLogoutAnswer> { actor, _ ->
                centerService.handleLogout(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）会话连接异常断开时清理在线态与群成员在线态。
            protoRequestSpawn<CenterSessionDisconnectedAsk, CenterSessionDisconnectedAnswer> { actor, _ ->
                centerService.handleSessionDisconnected(ensureState(actor), this)
            }

            // 功能：（CenterStart Nacos 订阅 -> CenterActor）检测到 Game 节点下线时批量清理该节点在线玩家。
            protoRequestSpawn<CenterGameOfflineAsk, CenterGameOfflineAnswer> { actor, _ ->
                centerService.handleGameOffline(ensureState(actor), this)
            }

            // 功能：（CenterStart Nacos 订阅 -> CenterActor）检测到 Chat 分片节点下线时清空对应群在线缓存待迁移。
            protoRequestSpawn<CenterChatNodeOfflineAsk, CenterChatNodeOfflineAnswer> { actor, _ ->
                centerService.handleChatNodeOffline(ensureState(actor), this)
            }

            /*******************全局房间路由与群管理*******************/

            // 功能：（Game.PlayerActor -> CenterActor）获取全服群聊目录列表与当前加入状态。
            protoRequestSpawn<CenterRoomListAsk, CenterRoomListAnswer> { actor, _ ->
                centerService.handleRoomList(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）创建持久化自定义群聊并轮询分配至 Chat 分片节点。
            protoRequestSpawn<CenterRoomCreateAsk, CenterRoomCreateAnswer> { actor, _ ->
                centerService.handleRoomCreate(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）加入指定群聊并同步群成员与历史消息。
            protoRequestSpawn<CenterRoomJoinAsk, CenterRoomJoinAnswer> { actor, _ ->
                centerService.handleRoomJoin(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）主动退出自定义群聊并更新持久化成员关系。
            protoRequestSpawn<CenterRoomLeaveAsk, CenterRoomLeaveAnswer> { actor, _ ->
                centerService.handleRoomLeave(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）查询指定群聊成员列表（含职级/在线态）与最新群公告。
            protoRequestSpawn<CenterRoomMembersAsk, CenterRoomMembersAnswer> { actor, _ ->
                centerService.handleRoomMembers(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）群主任命或撤销群管理员职级并广播群内通知。
            protoRequestSpawn<CenterRoomSetRoleAsk, CenterRoomSetRoleAnswer> { actor, _ ->
                centerService.handleRoomSetRole(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）群主或管理员按职级权限移出指定群成员。
            protoRequestSpawn<CenterRoomKickAsk, CenterRoomKickAnswer> { actor, _ ->
                centerService.handleRoomKick(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）群主或管理员更新置顶群公告并全群同步推送。
            protoRequestSpawn<CenterRoomUpdateNoticeAsk, CenterRoomUpdateNoticeAnswer> { actor, _ ->
                centerService.handleRoomUpdateNotice(ensureState(actor), this)
            }

            /*******************群聊路由与私聊*******************/

            // 功能：（Game.PlayerActor -> CenterActor）路由群聊消息至对应 Chat 节点或处理一对一私聊持久化与推送。
            protoRequestSpawn<CenterChatSendAsk, CenterChatSendAnswer> { actor, _ ->
                centerService.handleChatSend(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）拉取群聊或一对一私聊的最近历史消息记录。
            protoRequestSpawn<CenterChatHistoryAsk, CenterChatHistoryAnswer> { actor, _ ->
                centerService.handleChatHistory(ensureState(actor), this)
            }

            /*******************好友与分组*******************/

            // 功能：（Game.PlayerActor -> CenterActor）查询玩家好友列表、分组与待处理好友申请。
            protoRequestSpawn<CenterFriendDataAsk, CenterFriendDataAnswer> { actor, _ ->
                centerService.handleFriendData(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）发起好友申请并实时推送给双方在线客户端。
            protoRequestSpawn<CenterFriendApplyAsk, CenterFriendApplyAnswer> { actor, _ ->
                centerService.handleFriendApply(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）审批好友申请（同意双向建链或拒绝清理）。
            protoRequestSpawn<CenterFriendHandleApplyAsk, CenterFriendHandleApplyAnswer> { actor, _ ->
                centerService.handleFriendHandleApply(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）双向解除好友关系并同步推送。
            protoRequestSpawn<CenterFriendDeleteAsk, CenterFriendDeleteAnswer> { actor, _ ->
                centerService.handleFriendDelete(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）新建自定义好友分组并持久化。
            protoRequestSpawn<CenterFriendGroupCreateAsk, CenterFriendGroupCreateAnswer> { actor, _ ->
                centerService.handleFriendGroupCreate(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）重命名自定义好友分组并同步更新组内好友归属。
            protoRequestSpawn<CenterFriendGroupRenameAsk, CenterFriendGroupRenameAnswer> { actor, _ ->
                centerService.handleFriendGroupRename(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）删除自定义好友分组并将组内好友自动移回默认分组。
            protoRequestSpawn<CenterFriendGroupDeleteAsk, CenterFriendGroupDeleteAnswer> { actor, _ ->
                centerService.handleFriendGroupDelete(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）将指定好友移动至目标好友分组。
            protoRequestSpawn<CenterFriendMoveGroupAsk, CenterFriendMoveGroupAnswer> { actor, _ ->
                centerService.handleFriendMoveGroup(ensureState(actor), this)
            }

            /*******************好友朋友圈*******************/

            // 功能：（Game.PlayerActor -> CenterActor）拉取仅自己与好友可见的朋友圈动态时间线。
            protoRequestSpawn<CenterMomentFeedAsk, CenterMomentFeedAnswer> { actor, _ ->
                centerService.handleMomentFeed(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）发布纯文字朋友圈动态并实时推送给好友。
            protoRequestSpawn<CenterMomentPublishAsk, CenterMomentPublishAnswer> { actor, _ ->
                centerService.handleMomentPublish(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）对朋友圈动态执行点赞或取消点赞并实时推送。
            protoRequestSpawn<CenterMomentLikeAsk, CenterMomentLikeAnswer> { actor, _ ->
                centerService.handleMomentLike(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）对朋友圈动态发表文字评论并实时推送。
            protoRequestSpawn<CenterMomentCommentAsk, CenterMomentCommentAnswer> { actor, _ ->
                centerService.handleMomentComment(ensureState(actor), this)
            }

            // 功能：（Game.PlayerActor -> CenterActor）删除本人发布的朋友圈动态并通知可见好友移除。
            protoRequestSpawn<CenterMomentDeleteAsk, CenterMomentDeleteAnswer> { actor, _ ->
                centerService.handleMomentDelete(ensureState(actor), this)
            }

            /*******************诊断与生命周期*******************/

            // 功能：（测试/运维诊断 -> CenterActor）获取当前全服在线玩家与群聊内存快照。
            protoRequestSpawn<CenterSnapshotAsk, CenterSnapshotAnswer> { actor, _ ->
                centerService.buildSnapshot(ensureState(actor))
            }

            // 功能：（停服清理 -> CenterActor）安全关闭全局单点 CenterActor。
            protoRequest<ActorShutdownAsk, ActorShutdownAnswer> { actor ->
                actor.close()
                ActorShutdownAnswer.newBuilder().setOk(true).build()
            }
        }
    }

    /*
     功能：节点停机时通知 CenterActor 优雅关闭。
     */
    override suspend fun onShutdown() {
        actorManagerService.finalizeProto(CenterActorId::class, ActorShutdownAsk.getDefaultInstance())
    }

    /*
     功能：懒初始化并返回 CenterActor 的全局唯一状态对象。
     */
    private fun ensureState(actor: Actor<CenterActorId, CenterActorState>): CenterActorState {
        if (!actor.hasState()) {
            actor.state = CenterActorState()
        }
        return actor.state
    }
}
