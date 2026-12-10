package chat.center.modules.center.manager

import chat.center.modules.center.model.CenterActorState
import chat.center.modules.center.model.OnlinePlayer
import chat.center.modules.center.model.SessionKey
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.rpc.Cluster
import chat.common.service.IService
import chat.proto.AccountLogoutPush
import chat.proto.ErrorCode
import chat.proto.LoginResp
import chat.proto.LogoutReason
import chat.proto.LogoutResp
import chat.proto.MsgId
import chat.proto.PlayerOnlinePush
import chat.proto.RoomUpdatePush
import chat.rpc.proto.CenterChatNodeOfflineAnswer
import chat.rpc.proto.CenterChatNodeOfflineAsk
import chat.rpc.proto.CenterGameOfflineAnswer
import chat.rpc.proto.CenterGameOfflineAsk
import chat.rpc.proto.CenterLoginAnswer
import chat.rpc.proto.CenterLoginAsk
import chat.rpc.proto.CenterLogoutAnswer
import chat.rpc.proto.CenterLogoutAsk
import chat.rpc.proto.CenterSessionDisconnectedAnswer
import chat.rpc.proto.CenterSessionDisconnectedAsk
import chat.rpc.proto.ChatJoinRoomAsk
import chat.rpc.proto.GameKickSessionAsk
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * Center 全局在线表、顶号双踢仲裁、群聊/私聊恢复与节点掉线清理管理器（由 CenterService 对外暴露）。
 */
object CenterLoginManager : IService {

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）处理玩家上线登记、同名顶号双踢仲裁、常驻大厅与持久化群聊自动重连恢复。
     */
    suspend fun handleLogin(state: CenterActorState, ask: CenterLoginAsk): CenterLoginAnswer {
        // 1. 校验用户名合法性，并确认当前连接会话尚未绑定其他在线账号
        val globalConfig = GlobalConfigModule.global
        val gameId = ask.gameId
        val sessionId = ask.sessionId
        val username = ask.request.loginName.trim()

        if (username.isEmpty() || username.length > globalConfig.maxUsernameLen) {
            return CenterLoginAnswer.newBuilder()
                .setResponse(
                    LoginResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("用户名不能为空且长度不能超过 ${globalConfig.maxUsernameLen} 个字符"),
                )
                .build()
        }

        val sessionKey = SessionKey(gameId, sessionId)
        val boundOnlinePlayer = state.sessionKey2OnlinePlayerMap[sessionKey]
        if (boundOnlinePlayer != null) {
            return CenterLoginAnswer.newBuilder()
                .setResponse(
                    LoginResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("当前连接已登录账号「${boundOnlinePlayer.username}」，请先退出"),
                )
                .build()
        }

        // 2. 检测同名账号是否已在线：若冲突则清理旧在线态、踢掉旧连接并拒绝新连接（顶号双踢）
        val existingOnlinePlayer = state.username2OnlinePlayerMap[username]
        if (existingOnlinePlayer != null) {
            logger.warn {
                "Center 触发同名顶号双踢冲突: username=$username, " +
                    "old=(${existingOnlinePlayer.gameId}, ${existingOnlinePlayer.sessionId}), new=($gameId, $sessionId)"
            }
            state.removePlayerAndBroadcast(existingOnlinePlayer, reason = "顶号冲突双踢")

            val accountLogoutPush = AccountLogoutPush.newBuilder()
                .setReason(LogoutReason.LogoutDuplicateConflict)
                .setMessage("检测到同名账号异地登录冲突，为保障安全双方均已强制下线，请重新登录")
                .build()
            Cluster.postGameByName(existingOnlinePlayer.gameId) { stub ->
                stub.kickSession(
                    GameKickSessionAsk.newBuilder()
                        .setSessionId(existingOnlinePlayer.sessionId)
                        .setMsgId(MsgId.MsgAccountLogoutPush)
                        .setBody(accountLogoutPush.toByteString())
                        .setReason("duplicate-login-conflict-old")
                        .build(),
                )
            }

            return CenterLoginAnswer.newBuilder()
                .setResponse(
                    LoginResp.newBuilder()
                        .setCode(ErrorCode.ErrDuplicateLoginConflict)
                        .setMessage("该用户名当前已在线，已触发顶号冲突保护，双方均已下线，请重新登录"),
                )
                .setKickConnection(true)
                .build()
        }

        // 3. 确保历史群聊已恢复且常驻公共大厅路由就绪
        val lobbyRoomRoute = state.ensureLobbyRoute()
        if (lobbyRoomRoute == null) {
            return CenterLoginAnswer.newBuilder()
                .setResponse(
                    LoginResp.newBuilder()
                        .setCode(ErrorCode.ErrServerUnavailable)
                        .setMessage("聊天房间服暂不可用，请稍后重试"),
                )
                .setKickConnection(true)
                .build()
        }

        // 4. 构建在线玩家实例并调用 Chat 房间服加入常驻公共大厅
        require(ask.playerId > 0L) { "登录请求缺少合法 playerId: username=$username" }
        val playerId = ask.playerId
        val accountId = ask.accountId.ifBlank { "${ask.request.loginType.name}_$username" }
        val onlinePlayer = OnlinePlayer(
            playerId = playerId,
            accountId = accountId,
            username = username,
            gameId = gameId,
            sessionId = sessionId,
            loginTime = System.currentTimeMillis(),
        )

        val joinAnswer = Cluster.callChat(lobbyRoomRoute.chatNodeId) { stub ->
            stub.joinRoom(
                ChatJoinRoomAsk.newBuilder()
                    .setRoomId(lobbyRoomRoute.roomId)
                    .setMember(onlinePlayer.toMemberRef())
                    .build(),
            )
        }
        if (joinAnswer == null || joinAnswer.code != ErrorCode.ErrOk) {
            return CenterLoginAnswer.newBuilder()
                .setResponse(
                    LoginResp.newBuilder()
                        .setCode(ErrorCode.ErrServerUnavailable)
                        .setMessage("进入公共大厅失败，请稍后重试"),
                )
                .setKickConnection(true)
                .build()
        }

        // 5. 登记全局在线表与会话索引，并标记已进入公共大厅
        state.username2OnlinePlayerMap[username] = onlinePlayer
        state.playerId2OnlinePlayerMap[onlinePlayer.playerId] = onlinePlayer
        state.playerId2UsernameMap[onlinePlayer.playerId] = onlinePlayer.username
        state.username2PlayerIdMap[onlinePlayer.username] = onlinePlayer.playerId
        state.sessionKey2OnlinePlayerMap[sessionKey] = onlinePlayer
        lobbyRoomRoute.onlineMemberIdSet.add(onlinePlayer.playerId)
        lobbyRoomRoute.playerId2MemberNameMap[onlinePlayer.playerId] = onlinePlayer.username
        onlinePlayer.joinedRoomIdSet.add(lobbyRoomRoute.roomId)

        // 6. 自动重新加入该玩家已归属的持久化自定义群聊（由目标 Chat 节点按需恢复历史）
        for (roomRoute in state.roomId2RoomRouteMap.values) {
            if (roomRoute.isLobby) {
                continue
            }
            if (!roomRoute.persistedMemberIdSet.contains(onlinePlayer.playerId)) {
                continue
            }
            val chatNodeId = state.resolveChatNodeId(roomRoute)
            if (chatNodeId == null) {
                continue
            }
            val rejoinAnswer = Cluster.callChat(chatNodeId) { stub ->
                stub.joinRoom(
                    ChatJoinRoomAsk.newBuilder()
                        .setRoomId(roomRoute.roomId)
                        .setMember(onlinePlayer.toMemberRef())
                        .build(),
                )
            }
            if (rejoinAnswer != null && rejoinAnswer.code == ErrorCode.ErrOk) {
                roomRoute.onlineMemberIdSet.add(onlinePlayer.playerId)
                roomRoute.playerId2MemberNameMap[onlinePlayer.playerId] = onlinePlayer.username
                onlinePlayer.joinedRoomIdSet.add(roomRoute.roomId)
            }
        }

        // 7. 向全服其余在线玩家广播该玩家上线推送及所加入群聊的最新人数变更
        val otherOnlinePlayers = state.playerId2OnlinePlayerMap.values.filter { it.playerId != onlinePlayer.playerId }
        val playerOnlinePush = PlayerOnlinePush.newBuilder()
            .setPlayer(onlinePlayer.toBrief(online = true))
            .setOnline(true)
            .build()
        state.broadcastToPlayers(otherOnlinePlayers, MsgId.MsgPlayerOnlinePush, playerOnlinePush)

        for (roomId in onlinePlayer.joinedRoomIdSet) {
            val roomRoute = state.roomId2RoomRouteMap[roomId]
            if (roomRoute == null) {
                continue
            }
            val roomUpdatePush = RoomUpdatePush.newBuilder()
                .setRoom(roomRoute.toBrief(joined = false))
                .setDeleted(false)
                .build()
            state.broadcastToPlayers(otherOnlinePlayers, MsgId.MsgRoomUpdatePush, roomUpdatePush)
        }

        // 8. 恢复最近私聊会话对端列表，组装并返回完整登录响应与会话绑定指令
        val recentPeers = state.findRecentPrivatePeers(username)
        val loginResp = LoginResp.newBuilder()
            .setCode(ErrorCode.ErrOk)
            .setMessage("登录成功")
            .setAccountId(accountId)
            .setSelf(onlinePlayer.toBrief(online = true))
            .addAllRooms(state.buildSortedRoomBriefs(onlinePlayer))
            .addAllOnlinePlayers(state.playerId2OnlinePlayerMap.values.map { it.toBrief(online = true) })
            .addAllLobbyHistory(joinAnswer.historyList)
            .addAllLobbyMembers(joinAnswer.membersList)
            .addAllRecentPrivatePeers(recentPeers)
            .build()

        logger.info {
            "Center 登录完成: playerId=${onlinePlayer.playerId}, accountId=$accountId, gameId=$gameId, " +
                "restoredRooms=${onlinePlayer.joinedRoomIdSet.size}, recentPrivatePeers=${recentPeers.size}"
        }
        return CenterLoginAnswer.newBuilder()
            .setResponse(loginResp)
            .setBindSession(true)
            .setPlayerId(onlinePlayer.playerId)
            .setUsername(onlinePlayer.username)
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）处理玩家主动退出登录，清理在线态与群在线成员并广播下线。
     */
    suspend fun handleLogout(state: CenterActorState, ask: CenterLogoutAsk): CenterLogoutAnswer {
        // 1. 校验当前会话是否处于已登录状态
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterLogoutAnswer.newBuilder()
                .setResponse(LogoutResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("当前尚未登录"))
                .build()
        }

        // 2. 清理全局在线态与群在线成员并广播下线，通知 Game 断开当前连接
        state.removePlayerAndBroadcast(onlinePlayer, reason = "主动退出登录")
        return CenterLogoutAnswer.newBuilder()
            .setResponse(LogoutResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("已退出登录"))
            .setKickConnection(true)
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）处理客户端 WebSocket 异常断连，清理在线态并通知所在群聊。
     */
    suspend fun handleSessionDisconnected(
        state: CenterActorState,
        ask: CenterSessionDisconnectedAsk,
    ): CenterSessionDisconnectedAnswer {
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer != null) {
            state.removePlayerAndBroadcast(onlinePlayer, reason = ask.reason)
        }
        return CenterSessionDisconnectedAnswer.newBuilder().setOk(true).build()
    }

    /*
     功能：（CenterStart Nacos 订阅 -> Center.CenterActor）检测到指定 Game 节点下线时，批量清理该节点上的全部在线玩家。
     */
    suspend fun handleGameOffline(state: CenterActorState, ask: CenterGameOfflineAsk): CenterGameOfflineAnswer {
        // 1. 筛选出挂载在已下线 Game 节点上的全部在线玩家快照
        val affectedOnlinePlayers = state.playerId2OnlinePlayerMap.values.filter { it.gameId == ask.gameId }.toList()

        // 2. 逐一清理在线态、退群在线成员并向全服广播离线推送
        if (affectedOnlinePlayers.isNotEmpty()) {
            logger.warn { "Center 检测到 Game 节点下线，批量清理在线玩家: gameId=${ask.gameId}, count=${affectedOnlinePlayers.size}" }
            for (onlinePlayer in affectedOnlinePlayers) {
                state.removePlayerAndBroadcast(onlinePlayer, reason = "Game 节点下线")
            }
        }
        return CenterGameOfflineAnswer.newBuilder().setOk(true).build()
    }

    /*
     功能：（CenterStart Nacos 订阅 -> Center.CenterActor）检测到指定 Chat 房间服下线时，清空关联群聊的在线缓存待下次访问自动迁移。
     */
    suspend fun handleChatNodeOffline(state: CenterActorState, ask: CenterChatNodeOfflineAsk): CenterChatNodeOfflineAnswer {
        // 1. 筛选出当前路由归属该已下线 Chat 节点的全部群聊
        val affectedRoomRoutes = state.roomId2RoomRouteMap.values.filter { it.chatNodeId.id == ask.chatNodeId }

        // 2. 清空受影响群聊的在线成员缓存，保留持久化成员以便下次访问自动迁移至健康 Chat 节点并恢复历史
        for (roomRoute in affectedRoomRoutes) {
            roomRoute.onlineMemberIdSet.clear()
            logger.warn { "Chat 节点下线，群聊待迁移至其余健康节点: chatNodeId=${ask.chatNodeId}, roomId=${roomRoute.roomId}, name=${roomRoute.roomName}" }
        }
        return CenterChatNodeOfflineAnswer.newBuilder().setOk(true).build()
    }
}
