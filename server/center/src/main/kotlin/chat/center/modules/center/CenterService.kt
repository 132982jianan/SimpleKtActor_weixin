package chat.center.modules.center

import chat.center.modules.center.manager.CenterChatManager
import chat.center.modules.center.manager.CenterFriendManager
import chat.center.modules.center.manager.CenterLoginManager
import chat.center.modules.center.manager.CenterMomentManager
import chat.center.modules.center.manager.CenterRoomManager
import chat.center.modules.center.model.CenterActorState
import chat.common.service.IService
import chat.common.service.SingletonFactory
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

/**
 * Center 领域服务唯一对外入口（SingletonFactory 注入各子 Manager）。
 */
object CenterService : IService {
    private val centerLoginManager: CenterLoginManager
        get() = SingletonFactory.getInst(CenterLoginManager::class.java)
    private val centerRoomManager: CenterRoomManager
        get() = SingletonFactory.getInst(CenterRoomManager::class.java)
    private val centerChatManager: CenterChatManager
        get() = SingletonFactory.getInst(CenterChatManager::class.java)
    private val centerFriendManager: CenterFriendManager
        get() = SingletonFactory.getInst(CenterFriendManager::class.java)
    private val centerMomentManager: CenterMomentManager
        get() = SingletonFactory.getInst(CenterMomentManager::class.java)

    /*
     功能：处理玩家登录登记、顶号双踢与群聊/私聊会话恢复。
     */
    suspend fun handleLogin(state: CenterActorState, ask: CenterLoginAsk): CenterLoginAnswer {
        return centerLoginManager.handleLogin(state, ask)
    }

    /*
     功能：处理玩家主动退出登录请求。
     */
    suspend fun handleLogout(state: CenterActorState, ask: CenterLogoutAsk): CenterLogoutAnswer {
        return centerLoginManager.handleLogout(state, ask)
    }

    /*
     功能：处理会话连接断开后的在线态与群成员清理。
     */
    suspend fun handleSessionDisconnected(
        state: CenterActorState,
        ask: CenterSessionDisconnectedAsk,
    ): CenterSessionDisconnectedAnswer {
        return centerLoginManager.handleSessionDisconnected(state, ask)
    }

    /*
     功能：处理 Game 节点下线事件，批量清理该节点上的在线玩家。
     */
    suspend fun handleGameOffline(state: CenterActorState, ask: CenterGameOfflineAsk): CenterGameOfflineAnswer {
        return centerLoginManager.handleGameOffline(state, ask)
    }

    /*
     功能：处理 Chat 分片节点下线事件，重置对应群聊的在线缓存待重新挂载。
     */
    suspend fun handleChatNodeOffline(
        state: CenterActorState,
        ask: CenterChatNodeOfflineAsk,
    ): CenterChatNodeOfflineAnswer {
        return centerLoginManager.handleChatNodeOffline(state, ask)
    }

    /*
     功能：查询全服群聊目录列表。
     */
    fun handleRoomList(state: CenterActorState, ask: CenterRoomListAsk): CenterRoomListAnswer {
        return centerRoomManager.handleRoomList(state, ask)
    }

    /*
     功能：创建自定义群聊并轮询分配至健康 Chat 分片节点。
     */
    suspend fun handleRoomCreate(state: CenterActorState, ask: CenterRoomCreateAsk): CenterRoomCreateAnswer {
        return centerRoomManager.handleRoomCreate(state, ask)
    }

    /*
     功能：处理玩家加入群聊请求。
     */
    suspend fun handleRoomJoin(state: CenterActorState, ask: CenterRoomJoinAsk): CenterRoomJoinAnswer {
        return centerRoomManager.handleRoomJoin(state, ask)
    }

    /*
     功能：处理玩家主动退出自定义群聊请求。
     */
    suspend fun handleRoomLeave(state: CenterActorState, ask: CenterRoomLeaveAsk): CenterRoomLeaveAnswer {
        return centerRoomManager.handleRoomLeave(state, ask)
    }

    /*
     功能：查询指定群聊的详细成员列表与群公告。
     */
    suspend fun handleRoomMembers(state: CenterActorState, ask: CenterRoomMembersAsk): CenterRoomMembersAnswer {
        return centerRoomManager.handleRoomMembers(state, ask)
    }

    /*
     功能：群主任命或撤销群管理员职级。
     */
    suspend fun handleRoomSetRole(state: CenterActorState, ask: CenterRoomSetRoleAsk): CenterRoomSetRoleAnswer {
        return centerRoomManager.handleRoomSetRole(state, ask)
    }

    /*
     功能：群主或管理员移出群成员。
     */
    suspend fun handleRoomKick(state: CenterActorState, ask: CenterRoomKickAsk): CenterRoomKickAnswer {
        return centerRoomManager.handleRoomKick(state, ask)
    }

    /*
     功能：群主或管理员更新置顶群公告。
     */
    suspend fun handleRoomUpdateNotice(
        state: CenterActorState,
        ask: CenterRoomUpdateNoticeAsk,
    ): CenterRoomUpdateNoticeAnswer {
        return centerRoomManager.handleRoomUpdateNotice(state, ask)
    }

    /*
     功能：处理群聊消息转发或一对一私聊持久化与推送。
     */
    suspend fun handleChatSend(state: CenterActorState, ask: CenterChatSendAsk): CenterChatSendAnswer {
        return centerChatManager.handleChatSend(state, ask)
    }

    /*
     功能：拉取群聊或一对一私聊的最近历史消息。
     */
    suspend fun handleChatHistory(state: CenterActorState, ask: CenterChatHistoryAsk): CenterChatHistoryAnswer {
        return centerChatManager.handleChatHistory(state, ask)
    }

    /*
     功能：查询好友列表、好友分组与待审批申请数据。
     */
    suspend fun handleFriendData(state: CenterActorState, ask: CenterFriendDataAsk): CenterFriendDataAnswer {
        return centerFriendManager.handleFriendData(state, ask)
    }

    /*
     功能：发起添加好友申请。
     */
    suspend fun handleFriendApply(state: CenterActorState, ask: CenterFriendApplyAsk): CenterFriendApplyAnswer {
        return centerFriendManager.handleFriendApply(state, ask)
    }

    /*
     功能：审批好友申请（同意或拒绝）。
     */
    suspend fun handleFriendHandleApply(
        state: CenterActorState,
        ask: CenterFriendHandleApplyAsk,
    ): CenterFriendHandleApplyAnswer {
        return centerFriendManager.handleFriendHandleApply(state, ask)
    }

    /*
     功能：双向删除好友关系。
     */
    suspend fun handleFriendDelete(state: CenterActorState, ask: CenterFriendDeleteAsk): CenterFriendDeleteAnswer {
        return centerFriendManager.handleFriendDelete(state, ask)
    }

    /*
     功能：创建自定义好友分组。
     */
    suspend fun handleFriendGroupCreate(
        state: CenterActorState,
        ask: CenterFriendGroupCreateAsk,
    ): CenterFriendGroupCreateAnswer {
        return centerFriendManager.handleFriendGroupCreate(state, ask)
    }

    /*
     功能：重命名自定义好友分组。
     */
    suspend fun handleFriendGroupRename(
        state: CenterActorState,
        ask: CenterFriendGroupRenameAsk,
    ): CenterFriendGroupRenameAnswer {
        return centerFriendManager.handleFriendGroupRename(state, ask)
    }

    /*
     功能：删除自定义好友分组并将好友移回默认分组。
     */
    suspend fun handleFriendGroupDelete(
        state: CenterActorState,
        ask: CenterFriendGroupDeleteAsk,
    ): CenterFriendGroupDeleteAnswer {
        return centerFriendManager.handleFriendGroupDelete(state, ask)
    }

    /*
     功能：将好友移动至目标好友分组。
     */
    suspend fun handleFriendMoveGroup(
        state: CenterActorState,
        ask: CenterFriendMoveGroupAsk,
    ): CenterFriendMoveGroupAnswer {
        return centerFriendManager.handleFriendMoveGroup(state, ask)
    }

    /*
     功能：拉取好友朋友圈动态时间线。
     */
    suspend fun handleMomentFeed(state: CenterActorState, ask: CenterMomentFeedAsk): CenterMomentFeedAnswer {
        return centerMomentManager.handleMomentFeed(state, ask)
    }

    /*
     功能：发布纯文字朋友圈动态。
     */
    suspend fun handleMomentPublish(state: CenterActorState, ask: CenterMomentPublishAsk): CenterMomentPublishAnswer {
        return centerMomentManager.handleMomentPublish(state, ask)
    }

    /*
     功能：点赞或取消点赞朋友圈动态。
     */
    suspend fun handleMomentLike(state: CenterActorState, ask: CenterMomentLikeAsk): CenterMomentLikeAnswer {
        return centerMomentManager.handleMomentLike(state, ask)
    }

    /*
     功能：对朋友圈动态发表文字评论。
     */
    suspend fun handleMomentComment(state: CenterActorState, ask: CenterMomentCommentAsk): CenterMomentCommentAnswer {
        return centerMomentManager.handleMomentComment(state, ask)
    }

    /*
     功能：删除本人发布的朋友圈动态。
     */
    suspend fun handleMomentDelete(state: CenterActorState, ask: CenterMomentDeleteAsk): CenterMomentDeleteAnswer {
        return centerMomentManager.handleMomentDelete(state, ask)
    }

    /*
     功能：构建当前全服在线玩家与群聊名称的内存快照（供诊断与测试使用）。
     */
    fun buildSnapshot(state: CenterActorState): CenterSnapshotAnswer {
        return CenterSnapshotAnswer.newBuilder()
            .addAllOnlineUsernames(state.username2OnlinePlayerMap.keys)
            .addAllRoomNames(state.roomId2RoomRouteMap.values.map { it.roomName })
            .build()
    }
}
