package chat.center.modules.center.manager

import chat.center.modules.center.model.CenterActorState
import chat.center.modules.center.model.OnlineUser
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

    suspend fun handleLogin(state: CenterActorState, ask: CenterLoginAsk): CenterLoginAnswer {
        val cfg = GlobalConfigModule.global
        val gameId = ask.gameId
        val sessionId = ask.sessionId
        val username = ask.request.loginName.trim()

        if (username.isEmpty() || username.length > cfg.maxUsernameLen) {
            return CenterLoginAnswer.newBuilder()
                .setResponse(
                    LoginResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("用户名不能为空且长度不能超过 ${cfg.maxUsernameLen} 个字符"),
                )
                .build()
        }

        val sessionKey = SessionKey(gameId, sessionId)
        val alreadyBound = state.sessionIndex[sessionKey]
        if (alreadyBound != null) {
            return CenterLoginAnswer.newBuilder()
                .setResponse(
                    LoginResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("当前连接已登录账号「${alreadyBound.username}」，请先退出"),
                )
                .build()
        }

        // 检查同名在线玩家 -> 触发顶号双踢安全保护
        val existingUser = state.onlineUsersByName[username]
        if (existingUser != null) {
            logger.warn {
                "Center 触发同名顶号双踢冲突: username=$username, " +
                    "old=(${existingUser.gameId}, ${existingUser.sessionId}), new=($gameId, $sessionId)"
            }
            state.removeUserAndBroadcast(existingUser, reason = "顶号冲突双踢")

            val oldKickPush = AccountLogoutPush.newBuilder()
                .setReason(LogoutReason.LogoutDuplicateConflict)
                .setMessage("检测到同名账号异地登录冲突，为保障安全双方均已强制下线，请重新登录")
                .build()
            Cluster.postGameByName(existingUser.gameId) { stub ->
                stub.kickSession(
                    GameKickSessionAsk.newBuilder()
                        .setSessionId(existingUser.sessionId)
                        .setMsgId(MsgId.MsgAccountLogoutPush)
                        .setBody(oldKickPush.toByteString())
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

        // 恢复全部持久化群聊并确保常驻大厅就绪
        val lobbyRoute = state.ensureLobbyRoute()
            ?: return CenterLoginAnswer.newBuilder()
                .setResponse(
                    LoginResp.newBuilder()
                        .setCode(ErrorCode.ErrServerUnavailable)
                        .setMessage("聊天房间服暂不可用，请稍后重试"),
                )
                .setKickConnection(true)
                .build()

        val playerId = if (ask.playerId > 0L) ask.playerId else state.nextFallbackPlayerId++
        val accountId = ask.accountId.ifBlank { "${ask.request.loginType.name}_$username" }
        val user = OnlineUser(
            playerId = playerId,
            accountId = accountId,
            username = username,
            gameId = gameId,
            sessionId = sessionId,
            loginTime = System.currentTimeMillis(),
        )

        val joinAnswer = Cluster.callChat(lobbyRoute.chatNodeId) { stub ->
            stub.joinRoom(
                ChatJoinRoomAsk.newBuilder()
                    .setRoomId(lobbyRoute.roomId)
                    .setMember(user.toMemberRef())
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

        state.onlineUsersByName[username] = user
        state.onlineUsersById[user.playerId] = user
        state.knownUsersById[user.playerId] = user.username
        state.knownUsersByName[user.username] = user.playerId
        state.sessionIndex[sessionKey] = user
        lobbyRoute.onlineMemberIds.add(user.playerId)
        lobbyRoute.memberNames[user.playerId] = user.username
        user.joinedRoomIds.add(lobbyRoute.roomId)

        // 自动重新挂载该玩家之前创建或加入的持久化自定义群聊（重启后无缝恢复！）
        for (route in state.rooms.values) {
            if (route.isLobby) continue
            if (!route.persistedMemberIds.contains(user.playerId)) continue
            if (!state.ensureRoomMounted(route)) continue
            val rejoin = Cluster.callChat(route.chatNodeId) { stub ->
                stub.joinRoom(
                    ChatJoinRoomAsk.newBuilder()
                        .setRoomId(route.roomId)
                        .setMember(user.toMemberRef())
                        .build(),
                )
            }
            if (rejoin != null && rejoin.code == ErrorCode.ErrOk) {
                route.onlineMemberIds.add(user.playerId)
                route.memberNames[user.playerId] = user.username
                user.joinedRoomIds.add(route.roomId)
            }
        }

        val otherUsers = state.onlineUsersById.values.filter { it.playerId != user.playerId }
        val onlinePush = PlayerOnlinePush.newBuilder()
            .setPlayer(user.toBrief(online = true))
            .setOnline(true)
            .build()
        state.broadcastToUsers(otherUsers, MsgId.MsgPlayerOnlinePush, onlinePush)

        for (rid in user.joinedRoomIds) {
            val route = state.rooms[rid] ?: continue
            val updatePush = RoomUpdatePush.newBuilder()
                .setRoom(route.toBrief(joined = false))
                .setDeleted(false)
                .build()
            state.broadcastToUsers(otherUsers, MsgId.MsgRoomUpdatePush, updatePush)
        }

        val recentPeers = state.findRecentPrivatePeers(username)
        val loginResp = LoginResp.newBuilder()
            .setCode(ErrorCode.ErrOk)
            .setMessage("登录成功")
            .setAccountId(accountId)
            .setSelf(user.toBrief(online = true))
            .addAllRooms(state.buildSortedRoomBriefs(user))
            .addAllOnlinePlayers(state.onlineUsersById.values.map { it.toBrief(online = true) })
            .addAllLobbyHistory(joinAnswer.historyList)
            .addAllLobbyMembers(joinAnswer.membersList)
            .addAllRecentPrivatePeers(recentPeers)
            .build()

        logger.info {
            "Center 登录完成: playerId=${user.playerId}, accountId=$accountId, gameId=$gameId, " +
                "restoredRooms=${user.joinedRoomIds.size}, recentPrivatePeers=${recentPeers.size}"
        }
        return CenterLoginAnswer.newBuilder()
            .setResponse(loginResp)
            .setBindSession(true)
            .setPlayerId(user.playerId)
            .setUsername(user.username)
            .build()
    }

    suspend fun handleLogout(state: CenterActorState, ask: CenterLogoutAsk): CenterLogoutAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterLogoutAnswer.newBuilder()
                .setResponse(LogoutResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("当前尚未登录"))
                .build()

        state.removeUserAndBroadcast(user, reason = "主动退出登录")
        return CenterLogoutAnswer.newBuilder()
            .setResponse(LogoutResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("已退出登录"))
            .setKickConnection(true)
            .build()
    }

    suspend fun handleSessionDisconnected(
        state: CenterActorState,
        ask: CenterSessionDisconnectedAsk,
    ): CenterSessionDisconnectedAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
        if (user != null) {
            state.removeUserAndBroadcast(user, reason = ask.reason)
        }
        return CenterSessionDisconnectedAnswer.newBuilder().setOk(true).build()
    }

    suspend fun handleGameOffline(state: CenterActorState, ask: CenterGameOfflineAsk): CenterGameOfflineAnswer {
        val affected = state.onlineUsersById.values.filter { it.gameId == ask.gameId }.toList()
        if (affected.isNotEmpty()) {
            logger.warn { "Center 检测到 Game 节点下线，批量清理在线玩家: gameId=${ask.gameId}, count=${affected.size}" }
            for (user in affected) {
                state.removeUserAndBroadcast(user, reason = "Game 节点下线")
            }
        }
        return CenterGameOfflineAnswer.newBuilder().setOk(true).build()
    }

    suspend fun handleChatNodeOffline(state: CenterActorState, ask: CenterChatNodeOfflineAsk): CenterChatNodeOfflineAnswer {
        // 群聊已持久化在 MongoDB，chat 节点下线时仅清空该群在线成员缓存，下次操作自动迁移到其余健康 Chat 节点并恢复历史
        val affectedRooms = state.rooms.values.filter { it.chatNodeId.id == ask.chatNodeId }
        for (route in affectedRooms) {
            route.onlineMemberIds.clear()
            logger.warn { "Chat 节点下线，群聊待迁移至其余健康节点: chatNodeId=${ask.chatNodeId}, roomId=${route.roomId}, name=${route.roomName}" }
        }
        return CenterChatNodeOfflineAnswer.newBuilder().setOk(true).build()
    }
}
