package chat.center.modules.center.model

import chat.common.actor.ActorStateBase
import chat.common.config.NodeKind
import chat.common.constant.ChatConstants
import chat.common.db.DbChatMessage
import chat.common.db.DbFriendProfile
import chat.common.db.DbMomentPost
import chat.common.db.DbPlayer
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.modules.id.IdService
import chat.common.mongo.Db
import chat.common.nacos.NacosServiceDiscovery
import chat.common.nacos.NodeId
import chat.common.rpc.Cluster
import chat.common.service.SingletonFactory
import chat.proto.ChatChannel
import chat.proto.ChatMessage
import chat.proto.MsgId
import chat.proto.PlayerOnlinePush
import chat.proto.RoomBrief
import chat.proto.RoomUpdatePush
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
    private val idService: IdService
        get() = SingletonFactory.getInst(IdService::class.java)

    // 按用户名索引的在线玩家映射
    val username2OnlinePlayerMap = linkedMapOf<String, OnlinePlayer>()
    // 按玩家 ID 索引的在线玩家映射
    val playerId2OnlinePlayerMap = linkedMapOf<Long, OnlinePlayer>()
    // 按 (gameId, sessionId) 索引的在线玩家映射
    val sessionKey2OnlinePlayerMap = hashMapOf<SessionKey, OnlinePlayer>()
    // 已知玩家 ID 到用户名的缓存映射
    val playerId2UsernameMap = hashMapOf<Long, String>()
    // 已知用户名到玩家 ID 的缓存映射
    val username2PlayerIdMap = hashMapOf<String, Long>()
    // 按群聊 ID 索引的群聊路由与元信息映射
    val roomId2RoomRouteMap = linkedMapOf<Long, RoomRoute>()
    // 按群聊名称索引的群聊 ID 唯一约束映射
    val roomName2RoomIdMap = hashMapOf<String, Long>()
    // 按私聊会话键索引的内存历史消息滑动窗口映射
    val conversationKey2PrivateHistoryMap = hashMapOf<String, ArrayDeque<ChatMessage>>()
    // 按玩家 ID 索引的好友与分组持久化档案缓存映射
    val playerId2FriendProfileMap = hashMapOf<Long, DbFriendProfile>()
    // 按动态 ID 索引的朋友圈动态内存缓存映射
    val postId2MomentPostMap = linkedMapOf<Long, DbMomentPost>()

    // 是否已从 MongoDB 完成历史群聊目录恢复
    var restoredFromDb: Boolean = false
    // 本地维护的下一个群聊 ID 下界
    var nextRoomId = GlobalConfigModule.global.lobbyRoomId + 1L

    /*
     功能：首次启动时从 MongoDB 恢复全部历史自建群聊，并轮询分配到健康 Chat 房间服节点。
     */
    suspend fun ensureRestoredFromDb() {
        // 1. 幂等校验：仅在首次启动时从 MongoDB 加载历史群聊
        if (restoredFromDb) {
            return
        }
        restoredFromDb = true

        // 2. 查询全部已持久化群聊文档并按 roomId 升序恢复
        val savedRooms = Db.dbChatRoom.findAll().sortedBy { it._id }
        var maxRoomId = GlobalConfigModule.global.lobbyRoomId
        for (doc in savedRooms) {
            if (doc._id > maxRoomId) {
                maxRoomId = doc._id
            }
            if (roomId2RoomRouteMap.containsKey(doc._id)) {
                continue
            }

            // 3. 为每个群聊选择健康的承载 Chat 节点（大厅固定单选，自建群轮询分片）
            val chatNode = if (doc.isLobby) {
                NacosServiceDiscovery.chooseSingle(NodeKind.chat)
            } else {
                NacosServiceDiscovery.chooseRoundRobin(NodeKind.chat)
            }
            if (chatNode == null) {
                continue
            }

            // 4. 还原成员名称缓存并构建 RoomRoute 写入内存目录索引
            val playerId2MemberNameMap = linkedMapOf<Long, String>()
            for ((k, v) in doc.memberNames) {
                val pid = k.toLongOrNull()
                if (pid != null) {
                    playerId2MemberNameMap[pid] = v
                }
            }
            if (doc.creatorPlayerId > 0L && doc.creatorName.isNotBlank()) {
                playerId2MemberNameMap.putIfAbsent(doc.creatorPlayerId, doc.creatorName)
            }
            val roomRoute = RoomRoute(
                roomId = doc._id,
                roomName = doc.roomName,
                isLobby = doc.isLobby,
                chatNodeId = chatNode.nodeId,
                creatorPlayerId = doc.creatorPlayerId,
                creatorName = doc.creatorName,
                createdAt = doc.createdAt,
                notice = doc.notice,
                adminPlayerIdSet = LinkedHashSet(doc.adminPlayerIds),
                persistedMemberIdSet = LinkedHashSet(doc.memberPlayerIds),
                playerId2MemberNameMap = playerId2MemberNameMap,
            )
            roomId2RoomRouteMap[doc._id] = roomRoute
            roomName2RoomIdMap[doc.roomName] = doc._id
            logger.info {
                "从 MongoDB 恢复群聊: roomId=${doc._id}, name=${doc.roomName}, members=${doc.memberPlayerIds.size}, chatNode=${chatNode.processName}"
            }
        }

        // 5. 推进本地 roomId 分配下界，防止与历史群聊 ID 冲突
        nextRoomId = maxOf(nextRoomId, maxRoomId + 1L)
    }

    /*
     功能：纯本地校验目标群聊所在 Chat 节点是否健康（不发 RPC）；原节点失活时本地切换路由至健康节点，由 ChatRoomActor 首次访问按需从 MongoDB 恢复。
     */
    fun resolveChatNodeId(roomRoute: RoomRoute): NodeId? {
        val targetNode = NacosServiceDiscovery.getNode(NodeKind.chat, roomRoute.chatNodeId)
        if (targetNode != null) {
            return targetNode.nodeId
        }
        val replacement = if (roomRoute.isLobby) {
            NacosServiceDiscovery.chooseSingle(NodeKind.chat)
        } else {
            NacosServiceDiscovery.chooseRoundRobin(NodeKind.chat)
        }
        if (replacement == null) {
            return null
        }
        roomRoute.chatNodeId = replacement.nodeId
        return replacement.nodeId
    }

    /*
     功能：恢复持久化群聊并确保常驻公共大厅路由元信息存在（纯内存校验，不发多余 RPC）。
     */
    suspend fun ensureLobbyRoute(): RoomRoute? {
        // 1. 先确保已从 MongoDB 恢复全服群聊目录
        ensureRestoredFromDb()
        val globalConfig = GlobalConfigModule.global

        // 2. 若公共大厅路由已存在，校验其承载的 Chat 节点是否可用并直接返回
        val existingRoomRoute = roomId2RoomRouteMap[globalConfig.lobbyRoomId]
        if (existingRoomRoute != null) {
            if (resolveChatNodeId(existingRoomRoute) != null) {
                return existingRoomRoute
            }
            return null
        }

        // 3. 首次初始化时选择一个健康 Chat 节点承载公共大厅
        val chatNode = NacosServiceDiscovery.chooseSingle(NodeKind.chat)
        if (chatNode == null) {
            return null
        }

        // 4. 构建公共大厅路由元信息，写入内存索引并持久化至 MongoDB
        val lobbyRoomRoute = RoomRoute(
            roomId = globalConfig.lobbyRoomId,
            roomName = globalConfig.lobbyRoomName,
            isLobby = true,
            chatNodeId = chatNode.nodeId,
            creatorPlayerId = ChatConstants.SYSTEM_PLAYER_ID,
            creatorName = ChatConstants.SYSTEM_SENDER_NAME,
            createdAt = System.currentTimeMillis(),
            notice = ChatConstants.DEFAULT_LOBBY_NOTICE,
        )
        roomId2RoomRouteMap[globalConfig.lobbyRoomId] = lobbyRoomRoute
        roomName2RoomIdMap[globalConfig.lobbyRoomName] = globalConfig.lobbyRoomId
        persistRoom(lobbyRoomRoute)
        logger.info { "常驻公共大厅路由初始化完成: roomId=${lobbyRoomRoute.roomId}, chatNode=${chatNode.processName}" }
        return lobbyRoomRoute
    }

    /*
     功能：将群聊路由元信息持久化写入 MongoDB。
     */
    suspend fun persistRoom(roomRoute: RoomRoute) {
        Db.dbChatRoom.replace(roomRoute.toDbDoc())
    }

    /*
     功能：通过全局 IdService 分配全局唯一的新群聊 roomId。
     */
    suspend fun allocateRoomId(): Long {
        val candidate = maxOf(idService.newRoomId(), nextRoomId)
        nextRoomId = candidate + 1L
        return candidate
    }

    /*
     功能：通过全局 IdService 分配全局唯一的私聊或系统消息 messageId。
     */
    suspend fun allocatePrivateMessageId(): Long {
        return idService.newMessageId()
    }

    /*
     功能：通过全局 IdService 分配全局唯一的朋友圈动态 postId。
     */
    suspend fun allocateMomentId(): Long {
        return idService.newMomentId()
    }

    /*
     功能：加载并规范化指定玩家的好友与分组持久化档案（命中内存缓存时直接返回，未命中时从 MongoDB 加载或初始化默认分组）。
     */
    suspend fun loadFriendProfile(playerId: Long, username: String): DbFriendProfile {
        // 1. 优先命中内存缓存，并在用户名变化时同步刷新缓存字段
        val cachedFriendProfile = playerId2FriendProfileMap[playerId]
        if (cachedFriendProfile != null) {
            if (username.isNotBlank() && cachedFriendProfile.username != username) {
                val updated = cachedFriendProfile.copy(username = username)
                playerId2FriendProfileMap[playerId] = updated
                return updated
            }
            return cachedFriendProfile
        }

        // 2. 缓存未命中时查询 MongoDB，不存在则初始化默认分组，存在则补齐默认分组并规范化
        val defaultGroup = GlobalConfigModule.global.defaultFriendGroupName
        val existingFriendProfile = Db.dbFriendProfile.findOne(playerId)
        val normalizedFriendProfile = if (existingFriendProfile == null) {
            DbFriendProfile(
                _id = playerId,
                username = username,
                groups = listOf(defaultGroup),
            )
        } else {
            val friendGroupNameList = existingFriendProfile.groups.toMutableList()
            if (!friendGroupNameList.contains(defaultGroup)) {
                friendGroupNameList.add(0, defaultGroup)
            }
            existingFriendProfile.copy(
                username = username.ifBlank { existingFriendProfile.username },
                groups = friendGroupNameList,
            )
        }

        // 3. 回填内存缓存，新建档案时立即落库保存
        playerId2FriendProfileMap[playerId] = normalizedFriendProfile
        if (existingFriendProfile == null) {
            Db.dbFriendProfile.replace(normalizedFriendProfile)
        }
        return normalizedFriendProfile
    }

    /*
     功能：将玩家好友与分组档案同步更新至内存缓存与 MongoDB。
     */
    suspend fun saveFriendProfile(friendProfile: DbFriendProfile) {
        playerId2FriendProfileMap[friendProfile._id] = friendProfile
        Db.dbFriendProfile.replace(friendProfile)
    }

    /*
     功能：按 playerId 解析玩家身份（依次查找在线表、已知缓存与 MongoDB 玩家主档）。
     */
    suspend fun resolvePlayerById(playerId: Long): Pair<Long, String>? {
        if (playerId <= 0L) {
            return null
        }

        // 1. 依次从在线玩家表与已知身份内存缓存快速查找
        val onlinePlayer = playerId2OnlinePlayerMap[playerId]
        if (onlinePlayer != null) {
            return onlinePlayer.playerId to onlinePlayer.username
        }
        val cachedUsername = playerId2UsernameMap[playerId]
        if (cachedUsername != null) {
            return playerId to cachedUsername
        }

        // 2. 缓存未命中时回源 MongoDB 玩家主档并回填双向名称缓存
        val dbPlayer = Db.dbPlayer.findOne(playerId)
        if (dbPlayer != null) {
            playerId2UsernameMap[dbPlayer._id] = dbPlayer.username
            username2PlayerIdMap[dbPlayer.username] = dbPlayer._id
            return dbPlayer._id to dbPlayer.username
        }
        return null
    }

    /*
     功能：按用户名解析玩家身份（依次查找在线表、已知缓存与 MongoDB 玩家主档）。
     */
    suspend fun resolvePlayerByName(username: String): Pair<Long, String>? {
        // 1. 依次从在线玩家表与已知身份内存缓存快速查找
        val onlinePlayer = username2OnlinePlayerMap[username]
        if (onlinePlayer != null) {
            return onlinePlayer.playerId to onlinePlayer.username
        }
        val cachedPlayerId = username2PlayerIdMap[username]
        if (cachedPlayerId != null) {
            return cachedPlayerId to username
        }

        // 2. 缓存未命中时按用户名查询 MongoDB 玩家主档并回填双向缓存
        val dbPlayer = Db.dbPlayer.findFirst(Filters.eq(DbPlayer::username.name, username))
        if (dbPlayer != null) {
            playerId2UsernameMap[dbPlayer._id] = dbPlayer.username
            username2PlayerIdMap[dbPlayer.username] = dbPlayer._id
            return dbPlayer._id to dbPlayer.username
        }
        return null
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor / Game.SessionActor）移出在线玩家、清理其所在群在线态并向全服广播离线推送。
     */
    suspend fun removePlayerAndBroadcast(onlinePlayer: OnlinePlayer, reason: String) {
        // 1. 从全服在线表、用户名索引与会话索引中移除该玩家
        if (playerId2OnlinePlayerMap.remove(onlinePlayer.playerId) == null) {
            return
        }
        username2OnlinePlayerMap.remove(onlinePlayer.username, onlinePlayer)
        sessionKey2OnlinePlayerMap.remove(onlinePlayer.sessionKey, onlinePlayer)

        // 2. 逐一退出其当前所在的群聊在线态（保留 persistedMemberIdSet 以便重登自动恢复）
        for (roomId in onlinePlayer.joinedRoomIdSet.toList()) {
            val roomRoute = roomId2RoomRouteMap[roomId]
            if (roomRoute == null) {
                continue
            }
            leaveRoomRoute(onlinePlayer, roomRoute, playerStillOnline = false, removeMembership = false)
        }

        // 3. 向其余全服在线玩家广播该玩家离线状态推送
        val playerOnlinePush = PlayerOnlinePush.newBuilder()
            .setPlayer(onlinePlayer.toBrief(online = false))
            .setOnline(false)
            .build()
        broadcastToPlayers(playerId2OnlinePlayerMap.values, MsgId.MsgPlayerOnlinePush, playerOnlinePush)
        logger.debug {
            "Center 完成玩家下线清理: playerId=${onlinePlayer.playerId}, username=${onlinePlayer.username}, reason=$reason, remainingOnline=${playerId2OnlinePlayerMap.size}"
        }
    }

    /*
     功能：（Center.CenterActor -> Chat.ChatRoomActor / Game.SessionActor）处理玩家离开群聊路由，按需移除持久化成员关系并广播群变更。
     */
    suspend fun leaveRoomRoute(
        onlinePlayer: OnlinePlayer,
        roomRoute: RoomRoute,
        playerStillOnline: Boolean,
        removeMembership: Boolean,
    ) {
        // 1. 清理群聊与玩家双向在线关联；若为主动退群或被踢则同步移除持久化成员并落库
        roomRoute.onlineMemberIdSet.remove(onlinePlayer.playerId)
        onlinePlayer.joinedRoomIdSet.remove(roomRoute.roomId)
        if (removeMembership) {
            roomRoute.persistedMemberIdSet.remove(onlinePlayer.playerId)
            roomRoute.adminPlayerIdSet.remove(onlinePlayer.playerId)
            roomRoute.playerId2MemberNameMap.remove(onlinePlayer.playerId)
            persistRoom(roomRoute)
        }

        // 2. 通过 RPC 通知对应 Chat 节点上的 ChatRoomActor 移出该在线成员
        Cluster.callChat(roomRoute.chatNodeId) { stub ->
            stub.leaveRoom(
                ChatLeaveRoomAsk.newBuilder()
                    .setRoomId(roomRoute.roomId)
                    .setPlayerId(onlinePlayer.playerId)
                    .setUsername(onlinePlayer.username)
                    .setPlayerStillOnline(playerStillOnline)
                    .build(),
            )
        }

        // 3. 向全服在线玩家广播群人数/元信息更新推送
        val roomUpdatePush = RoomUpdatePush.newBuilder()
            .setRoom(roomRoute.toBrief(joined = false))
            .setDeleted(false)
            .build()
        broadcastToPlayers(playerId2OnlinePlayerMap.values, MsgId.MsgRoomUpdatePush, roomUpdatePush)
    }

    /*
     功能：构建面向指定玩家排序后的全服群聊简要列表（大厅置顶，其余按 roomId 升序）。
     */
    fun buildSortedRoomBriefs(onlinePlayer: OnlinePlayer): List<RoomBrief> {
        return roomId2RoomRouteMap.values
            .sortedWith(compareByDescending<RoomRoute> { it.isLobby }.thenBy { it.roomId })
            .map { roomRoute ->
                val joined = roomRoute.isMember(onlinePlayer.playerId)
                roomRoute.toBrief(joined = joined)
            }
    }

    /*
     功能：生成一对一私聊双方顺序无关的稳定会话键。
     */
    fun privateHistoryKey(playerA: String, playerB: String): String {
        if (playerA <= playerB) {
            return "$playerA#$playerB"
        } else {
            return "$playerB#$playerA"
        }
    }

    /*
     功能：追加一条一对一私聊消息至内存滑动窗口并持久化至 MongoDB。
     */
    suspend fun appendPrivateHistory(conversationKey: String, chatMessage: ChatMessage) {
        val limit = GlobalConfigModule.global.maxHistorySize
        if (!conversationKey2PrivateHistoryMap.containsKey(conversationKey)) {
            loadPrivateHistory(conversationKey, limit)
        }
        val historyDeque = conversationKey2PrivateHistoryMap.getOrPut(conversationKey) { ArrayDeque() }
        historyDeque.addLast(chatMessage)
        while (historyDeque.size > limit) {
            historyDeque.removeFirst()
        }
        Db.dbChatMessage.replace(DbChatMessage.fromProto(DbChatMessage.privateConversationKey(conversationKey), chatMessage))
    }

    /*
     功能：加载指定私聊会话最近 limit 条历史消息（缓存未命中时从 MongoDB 恢复，已缓存空记录时不再重复查库）。
     */
    suspend fun loadPrivateHistory(conversationKey: String, limit: Int): List<ChatMessage> {
        // 1. 优先命中内存滑动窗口缓存
        val cachedHistory = conversationKey2PrivateHistoryMap[conversationKey]
        if (cachedHistory != null) {
            return cachedHistory.takeLast(limit)
        }

        // 2. 缓存未命中时从 MongoDB 倒序拉取最近上限条消息
        val maxLimit = GlobalConfigModule.global.maxHistorySize
        val historyMessageDocList = Db.dbChatMessage.findSortedLimit(
            filter = Filters.eq(DbChatMessage::conversationKey.name, DbChatMessage.privateConversationKey(conversationKey)),
            sort = Sorts.descending(DbChatMessage::timestamp.name, DbChatMessage::_id.name),
            limit = maxLimit,
        )

        // 3. 按时间正序装入队列并回填内存缓存，返回最近 limit 条记录
        val historyDeque = ArrayDeque<ChatMessage>()
        for (messageDoc in historyMessageDocList.asReversed()) {
            historyDeque.addLast(messageDoc.toProto())
        }
        conversationKey2PrivateHistoryMap[conversationKey] = historyDeque
        return historyDeque.takeLast(limit)
    }

    /*
     功能：从 MongoDB 查询当前玩家最近有过私聊记录的对端用户名列表（供登录后恢复会话列表）。
     */
    suspend fun findRecentPrivatePeers(username: String): List<String> {
        // 1. 构造筛选条件，查询与当前用户相关的最近私聊消息文档
        val recentPeerUsernameSet = LinkedHashSet<String>()
        val filter = Filters.and(
            Filters.eq(DbChatMessage::channel.name, ChatChannel.ChatChannelPrivate.number),
            Filters.or(
                Filters.eq(DbChatMessage::senderName.name, username),
                Filters.eq(DbChatMessage::targetUsername.name, username),
            ),
        )
        val recentPrivateMessageDocList = Db.dbChatMessage.findSortedLimit(
            filter = filter,
            sort = Sorts.descending(DbChatMessage::timestamp.name, DbChatMessage::_id.name),
            limit = GlobalConfigModule.global.maxHistorySize,
        )

        // 2. 提取每条消息的对端用户名并按最近活跃顺序去重汇总
        for (messageDoc in recentPrivateMessageDocList) {
            val peerUsername = if (messageDoc.senderName == username) {
                messageDoc.targetUsername
            } else {
                messageDoc.senderName
            }
            if (peerUsername.isNotBlank() && peerUsername != username) {
                recentPeerUsernameSet.add(peerUsername)
            }
        }
        return recentPeerUsernameSet.toList()
    }

    /*
     功能：（Center.CenterActor -> Game.SessionActor）按目标 Game 节点聚合，向多名在线玩家批量或单播推送下行消息。
     */
    fun broadcastToPlayers(onlinePlayers: Collection<OnlinePlayer>, msgId: MsgId, payload: MessageLite) {
        if (onlinePlayers.isEmpty()) {
            return
        }

        // 1. 序列化下行消息体并按玩家所在的 Game 节点分组聚合 sessionId
        val body = payload.toByteString()
        val gameId2SessionIdsMap = onlinePlayers.groupBy({ it.gameId }, { it.sessionId })

        // 2. 逐节点投递 RPC：单会话走单播推送，多会话合并走批量推送
        for ((gameId, sessionIds) in gameId2SessionIdsMap) {
            if (sessionIds.isEmpty()) {
                continue
            }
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
