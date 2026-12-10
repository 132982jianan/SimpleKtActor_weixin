package chat.center.modules.center.model

import chat.common.actor.ActorStateBase
import chat.common.config.NodeKind
import chat.common.db.DbChatMessage
import chat.common.db.DbFriendProfile
import chat.common.db.DbMomentPost
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.mongo.Db
import chat.common.nacos.NacosServiceDiscovery
import chat.common.rpc.Cluster
import chat.proto.ChatChannel
import chat.proto.ChatMessage
import chat.proto.ErrorCode
import chat.proto.MsgId
import chat.proto.RoomBrief
import chat.proto.RoomUpdatePush
import chat.proto.UserOnlinePush
import chat.rpc.proto.ChatCreateRoomAsk
import chat.rpc.proto.ChatLeaveRoomAsk
import chat.rpc.proto.GameBatchPushAsk
import chat.rpc.proto.GamePushSessionAsk
import com.google.protobuf.MessageLite
import com.mongodb.client.model.Filters
import com.mongodb.client.model.Sorts
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * Center 全局单点 Actor 状态：
 * 维护全服在线玩家、持久化群聊目录与多 Chat 节点路由映射、可恢复的 1 对 1 私聊历史、好友与分组、朋友圈动态。
 */
class CenterActorState : ActorStateBase<CenterActorId> {
    val onlineUsersByName = linkedMapOf<String, OnlineUser>()
    val onlineUsersById = linkedMapOf<Long, OnlineUser>()
    val sessionIndex = hashMapOf<SessionKey, OnlineUser>()
    val knownUsersById = hashMapOf<Long, String>()
    val knownUsersByName = hashMapOf<String, Long>()
    val rooms = linkedMapOf<Long, RoomRoute>()
    val roomNameIndex = hashMapOf<String, Long>()
    val privateHistories = hashMapOf<String, ArrayDeque<ChatMessage>>()
    val friendProfiles = hashMapOf<Long, DbFriendProfile>()
    val momentPosts = linkedMapOf<Long, DbMomentPost>()

    var restoredFromDb: Boolean = false
    var nextFallbackUserId = 10001L
    var nextRoomId = GlobalConfigModule.global.lobbyRoomId + 1L
    var nextFallbackPrivateMsgId = 1L
    var nextFallbackMomentId = 1L

    /**
     * 首次启动时从 MongoDB 恢复所有历史自建群聊，并按轮询分配到健康 Chat 房间服节点。
     */
    suspend fun ensureRestoredFromDb() {
        if (restoredFromDb) return
        restoredFromDb = true
        if (!Db.initialized) return

        val savedRooms = Db.dbChatRoom.findAll().sortedBy { it._id }
        var maxRoomId = GlobalConfigModule.global.lobbyRoomId
        for (doc in savedRooms) {
            if (doc._id > maxRoomId) maxRoomId = doc._id
            if (rooms.containsKey(doc._id)) continue
            val chatNode = if (doc.isLobby) {
                NacosServiceDiscovery.chooseSingle(NodeKind.chat)
            } else {
                NacosServiceDiscovery.chooseRoundRobin(NodeKind.chat)
            } ?: continue
            val memberNames = linkedMapOf<Long, String>()
            for ((k, v) in doc.memberNames) {
                k.toLongOrNull()?.let { uid -> memberNames[uid] = v }
            }
            if (doc.creatorUserId > 0L && doc.creatorName.isNotBlank()) {
                memberNames.putIfAbsent(doc.creatorUserId, doc.creatorName)
            }
            val route = RoomRoute(
                roomId = doc._id,
                roomName = doc.roomName,
                isLobby = doc.isLobby,
                chatNodeId = chatNode.nodeId,
                creatorUserId = doc.creatorUserId,
                creatorName = doc.creatorName,
                createdAt = doc.createdAt,
                notice = doc.notice,
                adminUserIds = LinkedHashSet(doc.adminUserIds),
                persistedMemberIds = LinkedHashSet(doc.memberUserIds),
                memberNames = memberNames,
            )
            rooms[doc._id] = route
            roomNameIndex[doc.roomName] = doc._id
            logger.info {
                "从 MongoDB 恢复群聊: roomId=${doc._id}, name=${doc.roomName}, members=${doc.memberUserIds.size}, chatNode=${chatNode.processName}"
            }
        }
        nextRoomId = maxOf(nextRoomId, maxRoomId + 1L)
    }

    suspend fun ensureRoomMounted(route: RoomRoute): Boolean {
        val currentNode = NacosServiceDiscovery.getNode(NodeKind.chat, route.chatNodeId)
        val targetNode = currentNode ?: run {
            val replacement = if (route.isLobby) {
                NacosServiceDiscovery.chooseSingle(NodeKind.chat)
            } else {
                NacosServiceDiscovery.chooseRoundRobin(NodeKind.chat)
            } ?: return false
            route.chatNodeId = replacement.nodeId
            replacement
        }
        val answer = Cluster.callChat(targetNode.nodeId) { stub ->
            stub.ensureRoom(
                ChatCreateRoomAsk.newBuilder()
                    .setRoomId(route.roomId)
                    .setRoomName(route.roomName)
                    .setIsLobby(route.isLobby)
                    .build(),
            )
        }
        return answer != null && answer.code == ErrorCode.ErrOk
    }

    suspend fun ensureLobbyRoute(): RoomRoute? {
        ensureRestoredFromDb()
        val cfg = GlobalConfigModule.global
        val existing = rooms[cfg.lobbyRoomId]
        if (existing != null) {
            if (ensureRoomMounted(existing)) return existing
            return null
        }
        val chatNode = NacosServiceDiscovery.chooseSingle(NodeKind.chat) ?: return null
        val route = RoomRoute(
            roomId = cfg.lobbyRoomId,
            roomName = cfg.lobbyRoomName,
            isLobby = true,
            chatNodeId = chatNode.nodeId,
            creatorUserId = 0L,
            creatorName = "系统",
            createdAt = System.currentTimeMillis(),
            notice = "欢迎来到分布式聊天室公共大厅！支持群聊、私聊、好友分组与朋友圈。",
        )
        if (!ensureRoomMounted(route)) {
            logger.warn { "在 ${chatNode.processName} 上初始化常驻大厅失败" }
            return null
        }
        rooms[cfg.lobbyRoomId] = route
        roomNameIndex[cfg.lobbyRoomName] = cfg.lobbyRoomId
        persistRoom(route)
        logger.info { "常驻公共大厅已挂载到房间服: roomId=${route.roomId}, chatNode=${chatNode.processName}" }
        return route
    }

    suspend fun persistRoom(route: RoomRoute) {
        if (!Db.initialized) return
        Db.dbChatRoom.replace(route.toDbDoc())
    }

    suspend fun allocateRoomId(): Long {
        if (Db.initialized) {
            val seq = Db.dbCounter.incrementCounter("roomId", "seq", 1L)
            val candidate = maxOf(GlobalConfigModule.global.lobbyRoomId + seq, nextRoomId)
            nextRoomId = candidate + 1L
            return candidate
        }
        return nextRoomId++
    }

    suspend fun allocatePrivateMessageId(): Long =
        if (Db.initialized) {
            Db.dbCounter.incrementCounter("messageId", "seq", 1L)
        } else {
            nextFallbackPrivateMsgId++
        }

    suspend fun allocateMomentId(): Long =
        if (Db.initialized) {
            Db.dbCounter.incrementCounter("momentId", "seq", 1L)
        } else {
            nextFallbackMomentId++
        }

    suspend fun loadFriendProfile(userId: Long, username: String): DbFriendProfile {
        val defaultGroup = GlobalConfigModule.global.defaultFriendGroupName
        val existing = friendProfiles[userId] ?: if (Db.initialized) {
            Db.dbFriendProfile.findOne(userId)
        } else {
            null
        }
        val normalized = if (existing == null) {
            DbFriendProfile(
                _id = userId,
                username = username,
                groups = listOf(defaultGroup),
            )
        } else {
            val groups = existing.groups.toMutableList()
            if (!groups.contains(defaultGroup)) {
                groups.add(0, defaultGroup)
            }
            existing.copy(
                username = username.ifBlank { existing.username },
                groups = groups,
            )
        }
        friendProfiles[userId] = normalized
        if (existing == null && Db.initialized) {
            Db.dbFriendProfile.replace(normalized)
        }
        return normalized
    }

    suspend fun saveFriendProfile(profile: DbFriendProfile) {
        friendProfiles[profile._id] = profile
        if (Db.initialized) {
            Db.dbFriendProfile.replace(profile)
        }
    }

    suspend fun resolveUserById(userId: Long): Pair<Long, String>? {
        if (userId <= 0L) return null
        onlineUsersById[userId]?.let { return it.userId to it.username }
        knownUsersById[userId]?.let { return userId to it }
        if (Db.initialized) {
            val player = Db.dbPlayer.findOne(userId)
            if (player != null) {
                knownUsersById[player._id] = player.username
                knownUsersByName[player.username] = player._id
                return player._id to player.username
            }
        }
        return null
    }

    suspend fun resolveUserByName(username: String): Pair<Long, String>? {
        onlineUsersByName[username]?.let { return it.userId to it.username }
        knownUsersByName[username]?.let { return it to username }
        if (Db.initialized) {
            val player = Db.dbPlayer.findFirst(Filters.eq("username", username))
            if (player != null) {
                knownUsersById[player._id] = player.username
                knownUsersByName[player.username] = player._id
                return player._id to player.username
            }
        }
        return null
    }

    suspend fun removeUserAndBroadcast(user: OnlineUser, reason: String) {
        if (onlineUsersById.remove(user.userId) == null) {
            return
        }
        onlineUsersByName.remove(user.username, user)
        sessionIndex.remove(user.sessionKey, user)

        for (roomId in user.joinedRoomIds.toList()) {
            val route = rooms[roomId] ?: continue
            // 离线仅移出在线成员集合，不移出 persistedMemberIds，重启或重登后自动恢复群聊
            leaveRoomRoute(user, route, userStillOnline = false, removeMembership = false)
        }

        val offlinePush = UserOnlinePush.newBuilder()
            .setUser(user.toBrief(online = false))
            .setOnline(false)
            .build()
        broadcastToUsers(onlineUsersById.values, MsgId.MsgUserOnlinePush, offlinePush)
        logger.debug { "Center 完成玩家下线清理: username=${user.username}, reason=$reason, remainingOnline=${onlineUsersById.size}" }
    }

    suspend fun leaveRoomRoute(
        user: OnlineUser,
        route: RoomRoute,
        userStillOnline: Boolean,
        removeMembership: Boolean,
    ) {
        route.onlineMemberIds.remove(user.userId)
        user.joinedRoomIds.remove(route.roomId)
        if (removeMembership) {
            route.persistedMemberIds.remove(user.userId)
            route.adminUserIds.remove(user.userId)
            route.memberNames.remove(user.userId)
            persistRoom(route)
        }

        Cluster.callChat(route.chatNodeId) { stub ->
            stub.leaveRoom(
                ChatLeaveRoomAsk.newBuilder()
                    .setRoomId(route.roomId)
                    .setUserId(user.userId)
                    .setUsername(user.username)
                    .setUserStillOnline(userStillOnline)
                    .build(),
            )
        }

        val updatePush = RoomUpdatePush.newBuilder()
            .setRoom(route.toBrief(joined = false))
            .setDeleted(false)
            .build()
        broadcastToUsers(onlineUsersById.values, MsgId.MsgRoomUpdatePush, updatePush)
    }

    fun buildSortedRoomBriefs(user: OnlineUser): List<RoomBrief> =
        rooms.values
            .sortedWith(compareByDescending<RoomRoute> { it.isLobby }.thenBy { it.roomId })
            .map { route ->
                val joined = route.isMember(user.userId)
                route.toBrief(joined = joined)
            }

    fun privateHistoryKey(userA: String, userB: String): String =
        if (userA <= userB) "$userA#$userB" else "$userB#$userA"

    suspend fun appendPrivateHistory(key: String, msg: ChatMessage) {
        val limit = GlobalConfigModule.global.maxHistorySize
        if (!privateHistories.containsKey(key) && Db.initialized) {
            loadPrivateHistory(key, limit)
        }
        val deque = privateHistories.getOrPut(key) { ArrayDeque() }
        deque.addLast(msg)
        while (deque.size > limit) {
            deque.removeFirst()
        }
        if (Db.initialized) {
            Db.dbChatMessage.replace(DbChatMessage.fromProto("pm:$key", msg))
        }
    }

    suspend fun loadPrivateHistory(key: String, limit: Int): List<ChatMessage> {
        val cached = privateHistories[key]
        if (cached != null && cached.isNotEmpty()) {
            return cached.takeLast(limit)
        }
        if (!Db.initialized) {
            return cached?.takeLast(limit).orEmpty()
        }
        val maxLimit = GlobalConfigModule.global.maxHistorySize
        val docs = Db.dbChatMessage.findSortedLimit(
            filter = Filters.eq("conversationKey", "pm:$key"),
            sort = Sorts.descending("timestamp", "_id"),
            limit = maxLimit,
        )
        val deque = ArrayDeque<ChatMessage>()
        for (doc in docs.asReversed()) {
            deque.addLast(doc.toProto())
        }
        privateHistories[key] = deque
        return deque.takeLast(limit)
    }

    suspend fun findRecentPrivatePeers(username: String): List<String> {
        val peers = LinkedHashSet<String>()
        if (Db.initialized) {
            val filter = Filters.and(
                Filters.eq("channel", ChatChannel.ChatChannelPrivate.number),
                Filters.or(
                    Filters.eq("senderName", username),
                    Filters.eq("targetUsername", username),
                ),
            )
            val recent = Db.dbChatMessage.findSortedLimit(
                filter = filter,
                sort = Sorts.descending("timestamp", "_id"),
                limit = GlobalConfigModule.global.maxHistorySize,
            )
            for (doc in recent) {
                val peer = if (doc.senderName == username) doc.targetUsername else doc.senderName
                if (peer.isNotBlank() && peer != username) {
                    peers.add(peer)
                }
            }
        } else {
            for ((key, msgs) in privateHistories) {
                if (msgs.isEmpty()) continue
                val parts = key.split("#")
                if (parts.size == 2) {
                    if (parts[0] == username) peers.add(parts[1])
                    else if (parts[1] == username) peers.add(parts[0])
                }
            }
        }
        return peers.toList()
    }

    fun broadcastToUsers(users: Collection<OnlineUser>, msgId: MsgId, payload: MessageLite) {
        if (users.isEmpty()) return
        val body = payload.toByteString()
        val grouped = users.groupBy({ it.gameId }, { it.sessionId })
        for ((gameId, sessionIds) in grouped) {
            if (sessionIds.isEmpty()) continue
            if (sessionIds.size == 1) {
                Cluster.postGameByName(gameId) { stub ->
                    stub.pushToSession(
                        GamePushSessionAsk.newBuilder()
                            .setSessionId(sessionIds[0])
                            .setMsgId(msgId)
                            .setBody(body)
                            .build(),
                    )
                }
            } else {
                Cluster.postGameByName(gameId) { stub ->
                    stub.batchPush(
                        GameBatchPushAsk.newBuilder()
                            .addAllSessionIds(sessionIds)
                            .setMsgId(msgId)
                            .setBody(body)
                            .build(),
                    )
                }
            }
        }
    }
}
