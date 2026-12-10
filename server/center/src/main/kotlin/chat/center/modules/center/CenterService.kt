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
    private val loginManager: CenterLoginManager
        get() = SingletonFactory.getInst(CenterLoginManager::class.java)
    private val roomManager: CenterRoomManager
        get() = SingletonFactory.getInst(CenterRoomManager::class.java)
    private val chatManager: CenterChatManager
        get() = SingletonFactory.getInst(CenterChatManager::class.java)
    private val friendManager: CenterFriendManager
        get() = SingletonFactory.getInst(CenterFriendManager::class.java)
    private val momentManager: CenterMomentManager
        get() = SingletonFactory.getInst(CenterMomentManager::class.java)

    suspend fun handleLogin(state: CenterActorState, ask: CenterLoginAsk): CenterLoginAnswer =
        loginManager.handleLogin(state, ask)

    suspend fun handleLogout(state: CenterActorState, ask: CenterLogoutAsk): CenterLogoutAnswer =
        loginManager.handleLogout(state, ask)

    suspend fun handleSessionDisconnected(
        state: CenterActorState,
        ask: CenterSessionDisconnectedAsk,
    ): CenterSessionDisconnectedAnswer = loginManager.handleSessionDisconnected(state, ask)

    suspend fun handleGameOffline(state: CenterActorState, ask: CenterGameOfflineAsk): CenterGameOfflineAnswer =
        loginManager.handleGameOffline(state, ask)

    suspend fun handleChatNodeOffline(state: CenterActorState, ask: CenterChatNodeOfflineAsk): CenterChatNodeOfflineAnswer =
        loginManager.handleChatNodeOffline(state, ask)

    fun handleRoomList(state: CenterActorState, ask: CenterRoomListAsk): CenterRoomListAnswer =
        roomManager.handleRoomList(state, ask)

    suspend fun handleRoomCreate(state: CenterActorState, ask: CenterRoomCreateAsk): CenterRoomCreateAnswer =
        roomManager.handleRoomCreate(state, ask)

    suspend fun handleRoomJoin(state: CenterActorState, ask: CenterRoomJoinAsk): CenterRoomJoinAnswer =
        roomManager.handleRoomJoin(state, ask)

    suspend fun handleRoomLeave(state: CenterActorState, ask: CenterRoomLeaveAsk): CenterRoomLeaveAnswer =
        roomManager.handleRoomLeave(state, ask)

    suspend fun handleRoomMembers(state: CenterActorState, ask: CenterRoomMembersAsk): CenterRoomMembersAnswer =
        roomManager.handleRoomMembers(state, ask)

    suspend fun handleRoomSetRole(state: CenterActorState, ask: CenterRoomSetRoleAsk): CenterRoomSetRoleAnswer =
        roomManager.handleRoomSetRole(state, ask)

    suspend fun handleRoomKick(state: CenterActorState, ask: CenterRoomKickAsk): CenterRoomKickAnswer =
        roomManager.handleRoomKick(state, ask)

    suspend fun handleRoomUpdateNotice(
        state: CenterActorState,
        ask: CenterRoomUpdateNoticeAsk,
    ): CenterRoomUpdateNoticeAnswer = roomManager.handleRoomUpdateNotice(state, ask)

    suspend fun handleChatSend(state: CenterActorState, ask: CenterChatSendAsk): CenterChatSendAnswer =
        chatManager.handleChatSend(state, ask)

    suspend fun handleChatHistory(state: CenterActorState, ask: CenterChatHistoryAsk): CenterChatHistoryAnswer =
        chatManager.handleChatHistory(state, ask)

    suspend fun handleFriendData(state: CenterActorState, ask: CenterFriendDataAsk): CenterFriendDataAnswer =
        friendManager.handleFriendData(state, ask)

    suspend fun handleFriendApply(state: CenterActorState, ask: CenterFriendApplyAsk): CenterFriendApplyAnswer =
        friendManager.handleFriendApply(state, ask)

    suspend fun handleFriendHandleApply(
        state: CenterActorState,
        ask: CenterFriendHandleApplyAsk,
    ): CenterFriendHandleApplyAnswer = friendManager.handleFriendHandleApply(state, ask)

    suspend fun handleFriendDelete(state: CenterActorState, ask: CenterFriendDeleteAsk): CenterFriendDeleteAnswer =
        friendManager.handleFriendDelete(state, ask)

    suspend fun handleFriendGroupCreate(
        state: CenterActorState,
        ask: CenterFriendGroupCreateAsk,
    ): CenterFriendGroupCreateAnswer = friendManager.handleFriendGroupCreate(state, ask)

    suspend fun handleFriendGroupRename(
        state: CenterActorState,
        ask: CenterFriendGroupRenameAsk,
    ): CenterFriendGroupRenameAnswer = friendManager.handleFriendGroupRename(state, ask)

    suspend fun handleFriendGroupDelete(
        state: CenterActorState,
        ask: CenterFriendGroupDeleteAsk,
    ): CenterFriendGroupDeleteAnswer = friendManager.handleFriendGroupDelete(state, ask)

    suspend fun handleFriendMoveGroup(
        state: CenterActorState,
        ask: CenterFriendMoveGroupAsk,
    ): CenterFriendMoveGroupAnswer = friendManager.handleFriendMoveGroup(state, ask)

    suspend fun handleMomentFeed(state: CenterActorState, ask: CenterMomentFeedAsk): CenterMomentFeedAnswer =
        momentManager.handleMomentFeed(state, ask)

    suspend fun handleMomentPublish(state: CenterActorState, ask: CenterMomentPublishAsk): CenterMomentPublishAnswer =
        momentManager.handleMomentPublish(state, ask)

    suspend fun handleMomentLike(state: CenterActorState, ask: CenterMomentLikeAsk): CenterMomentLikeAnswer =
        momentManager.handleMomentLike(state, ask)

    suspend fun handleMomentComment(state: CenterActorState, ask: CenterMomentCommentAsk): CenterMomentCommentAnswer =
        momentManager.handleMomentComment(state, ask)

    suspend fun handleMomentDelete(state: CenterActorState, ask: CenterMomentDeleteAsk): CenterMomentDeleteAnswer =
        momentManager.handleMomentDelete(state, ask)

    fun buildSnapshot(state: CenterActorState): CenterSnapshotAnswer =
        CenterSnapshotAnswer.newBuilder()
            .addAllOnlineUsernames(state.onlineUsersByName.keys)
            .addAllRoomNames(state.rooms.values.map { it.roomName })
            .build()
}
