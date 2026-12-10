package chat.center

import chat.center.modules.center.model.CenterActorId
import chat.common.actor.ActorManagerService
import chat.common.config.MongoYamlConfig
import chat.common.config.NodeKind
import chat.common.constant.PackageConstant
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.mongo.Db
import chat.common.mongo.Mongo
import chat.common.nacos.NacosServiceDiscovery
import chat.common.nacos.NodeId
import chat.common.nacos.NodeInfo
import chat.common.rpc.RpcClient
import chat.common.service.ServiceLifecycle
import chat.common.service.SingletonFactory
import com.mongodb.ConnectionString
import com.mongodb.kotlin.client.coroutine.MongoDatabase
import chat.proto.AccountLogoutPush
import chat.proto.ChatChannel
import chat.proto.ChatHistoryReq
import chat.proto.ChatSendReq
import chat.proto.ErrorCode
import chat.proto.FriendApplyReq
import chat.proto.FriendGroupCreateReq
import chat.proto.FriendGroupDeleteReq
import chat.proto.FriendGroupRenameReq
import chat.proto.FriendHandleApplyReq
import chat.proto.FriendMoveGroupReq
import chat.proto.LoginReq
import chat.proto.LoginType
import chat.proto.LogoutReason
import chat.proto.MomentCommentReq
import chat.proto.MomentDeleteReq
import chat.proto.MomentFeedReq
import chat.proto.MomentLikeReq
import chat.proto.MomentPublishReq
import chat.proto.MsgId
import chat.proto.RoomCreateReq
import chat.proto.RoomJoinReq
import chat.proto.RoomKickReq
import chat.proto.RoomLeaveReq
import chat.proto.RoomMembersReq
import chat.proto.RoomRole
import chat.proto.RoomSetRoleReq
import chat.proto.RoomUpdateNoticeReq
import chat.rpc.proto.CenterChatHistoryAnswer
import chat.rpc.proto.CenterChatHistoryAsk
import chat.rpc.proto.CenterChatSendAnswer
import chat.rpc.proto.CenterChatSendAsk
import chat.rpc.proto.CenterFriendApplyAnswer
import chat.rpc.proto.CenterFriendApplyAsk
import chat.rpc.proto.CenterFriendDataAnswer
import chat.rpc.proto.CenterFriendDataAsk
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
import chat.rpc.proto.CenterRoomMembersAnswer
import chat.rpc.proto.CenterRoomMembersAsk
import chat.rpc.proto.CenterRoomSetRoleAnswer
import chat.rpc.proto.CenterRoomSetRoleAsk
import chat.rpc.proto.CenterRoomUpdateNoticeAnswer
import chat.rpc.proto.CenterRoomUpdateNoticeAsk
import chat.rpc.proto.CenterSnapshotAnswer
import chat.rpc.proto.CenterSnapshotAsk
import chat.rpc.proto.GameBatchPushAnswer
import chat.rpc.proto.GameBatchPushAsk
import chat.rpc.proto.GameBroadcastAllAnswer
import chat.rpc.proto.GameBroadcastAllAsk
import chat.rpc.proto.GameKickSessionAnswer
import chat.rpc.proto.GameKickSessionAsk
import chat.rpc.proto.GamePushSessionAnswer
import chat.rpc.proto.GamePushSessionAsk
import chat.rpc.proto.GameRpcServiceGrpcKt
import chat.server.modules.room.rpc.ChatRoomRpcServiceImpl
import io.grpc.Server
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assumptions
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CenterAndChatClusterTest {

    data class GameEvent(val sessionId: Long, val msgId: MsgId, val body: ByteArray, val kicked: Boolean)

    private class FakeGameRpcService(val events: CopyOnWriteArrayList<GameEvent>) :
        GameRpcServiceGrpcKt.GameRpcServiceCoroutineImplBase() {
        override suspend fun pushToSession(request: GamePushSessionAsk): GamePushSessionAnswer {
            events.add(GameEvent(request.sessionId, request.msgId, request.body.toByteArray(), false))
            return GamePushSessionAnswer.newBuilder().setOk(true).build()
        }

        override suspend fun batchPush(request: GameBatchPushAsk): GameBatchPushAnswer {
            for (sid in request.sessionIdsList) {
                events.add(GameEvent(sid, request.msgId, request.body.toByteArray(), false))
            }
            return GameBatchPushAnswer.newBuilder().setDeliveredCount(request.sessionIdsCount).build()
        }

        override suspend fun broadcastAll(request: GameBroadcastAllAsk): GameBroadcastAllAnswer {
            return GameBroadcastAllAnswer.newBuilder().setDeliveredCount(0).build()
        }

        override suspend fun kickSession(request: GameKickSessionAsk): GameKickSessionAnswer {
            events.add(GameEvent(request.sessionId, request.msgId, request.body.toByteArray(), true))
            return GameKickSessionAnswer.newBuilder().setOk(true).build()
        }
    }

    private lateinit var actorManager: ActorManagerService
    private var testDatabase: MongoDatabase? = null
    private var chatServer: Server? = null
    private var game1Server: Server? = null
    private var game2Server: Server? = null
    private val game1Events = CopyOnWriteArrayList<GameEvent>()
    private val game2Events = CopyOnWriteArrayList<GameEvent>()

    @BeforeTest
    fun setUp() {
        runBlocking {
            val envMongoUri = System.getenv("CHAT_TEST_MONGO_URI")
            val mongoUri = if (envMongoUri != null && envMongoUri.isNotBlank()) {
                envMongoUri
            } else {
                "mongodb://127.0.0.1:37017"
            }
            Assumptions.assumeTrue(isMongoReachable(mongoUri), "跳过集群测试：MongoDB 不可达 ($mongoUri)")

            Mongo.init(MongoYamlConfig(uri = mongoUri, database = "chat_center_test_${UUID.randomUUID().toString().replace("-", "").take(12)}"))
            val database = Mongo.getDatabase()
            testDatabase = database
            Db.start(database)

            game1Events.clear()
            game2Events.clear()
            ServiceLifecycle.init(
            PackageConstant.COMMON_SERVICES,
            PackageConstant.CENTER_SERVICES,
            PackageConstant.CHAT_SERVICES,
        )
            ServiceLifecycle.start()
            actorManager = SingletonFactory.getInst(ActorManagerService::class.java)

            val chatPort = ServerSocket(0).use { it.localPort }
            val game1Port = ServerSocket(0).use { it.localPort }
            val game2Port = ServerSocket(0).use { it.localPort }

            chatServer = NettyServerBuilder.forPort(chatPort)
                .addService(SingletonFactory.getInst(ChatRoomRpcServiceImpl::class.java))
                .build()
                .start()
            game1Server = NettyServerBuilder.forPort(game1Port)
                .addService(FakeGameRpcService(game1Events))
                .build()
                .start()
            game2Server = NettyServerBuilder.forPort(game2Port)
                .addService(FakeGameRpcService(game2Events))
                .build()
                .start()

            NacosServiceDiscovery.overrideNodesForTest(
                NodeKind.chat,
                listOf(NodeInfo(NodeKind.chat, NodeId(1), "127.0.0.1", chatPort, "127.0.0.1", 0, 0, 1L, "chat1")),
            )
            NacosServiceDiscovery.overrideNodesForTest(
                NodeKind.game,
                listOf(
                    NodeInfo(NodeKind.game, NodeId(1), "127.0.0.1", game1Port, "127.0.0.1", 8081, 0, 1L, "game1"),
                    NodeInfo(NodeKind.game, NodeId(2), "127.0.0.1", game2Port, "127.0.0.1", 8082, 0, 1L, "game2"),
                ),
            )
        }
    }

    @AfterTest
    fun tearDown() {
        runBlocking {
            NacosServiceDiscovery.clearForTest()
            RpcClient.closeAll()
            ServiceLifecycle.shutdown()
            game1Server?.shutdownNow()
            game2Server?.shutdownNow()
            chatServer?.shutdownNow()
            game1Server = null
            game2Server = null
            chatServer = null
            try {
                testDatabase?.drop()
            } finally {
                testDatabase = null
                Mongo.close()
            }
        }
    }

    private fun isMongoReachable(uri: String): Boolean {
        val hostPort = ConnectionString(uri).hosts.firstOrNull()
        if (hostPort == null) {
            return false
        }
        val parts = hostPort.split(":")
        val host = parts[0]
        val port = parts.getOrNull(1)?.toIntOrNull() ?: 27017
        return runCatching {
            Socket().use { it.connect(InetSocketAddress(host, port), 800) }
            true
        }.getOrDefault(false)
    }

    @Test
    fun `center login duplicate double kick rooms history cap and private chat`() {
        runBlocking {
            val cfg = GlobalConfigModule.global

            // 正常登录自动入公共大厅
            val loginA = callLogin("game1", 1L, 10001L, "Alice")
            assertEquals(ErrorCode.ErrOk, loginA.response.code)
            assertTrue(loginA.bindSession)
            assertEquals(cfg.lobbyRoomName, loginA.response.getRooms(0).roomName)

            val loginB = callLogin("game2", 2L, 10002L, "Bob")
            assertEquals(ErrorCode.ErrOk, loginB.response.code)

            // 不能退出公共大厅
            val leaveLobby = callRoomLeave("game1", 1L, 10001L, cfg.lobbyRoomId)
            assertEquals(ErrorCode.ErrRoomCannotLeaveLobby, leaveLobby.response.code)

            // 创建自定义群聊 + Bob 加入 + 发送 230 条消息校验截断至 Luban maxHistorySize（200 条）
            val created = callRoomCreate("game1", 1L, 10001L, "技术茶馆")
            assertEquals(ErrorCode.ErrOk, created.response.code)
            val roomId = created.response.room.roomId

            assertEquals(ErrorCode.ErrRoomNameExists, callRoomCreate("game2", 2L, 10002L, "技术茶馆").response.code)
            assertEquals(ErrorCode.ErrOk, callRoomJoin("game2", 2L, 10002L, roomId).response.code)

            for (i in 1..230) {
                val send = callChatSend(
                    "game1",
                    1L,
                    10001L,
                    ChatSendReq.newBuilder()
                        .setChannel(ChatChannel.ChatChannelRoom)
                        .setRoomId(roomId)
                        .setContent("m-$i")
                        .build(),
                )
                assertEquals(ErrorCode.ErrOk, send.response.code)
        }

        val hist = callChatHistory(
            "game2",
            2L,
            10002L,
            ChatHistoryReq.newBuilder().setChannel(ChatChannel.ChatChannelRoom).setRoomId(roomId).build(),
        )
        assertEquals(cfg.maxHistorySize, hist.response.messagesCount)
        assertEquals("m-31", hist.response.getMessages(0).content)
        assertEquals("m-230", hist.response.getMessages(199).content)

        // 1 对 1 私聊
        val pmSend = callChatSend(
            "game1",
            1L,
            10001L,
            ChatSendReq.newBuilder()
                .setChannel(ChatChannel.ChatChannelPrivate)
                .setTargetUsername("Bob")
                .setContent("私聊测试")
                .build(),
        )
        assertEquals(ErrorCode.ErrOk, pmSend.response.code)
        val pmHist = callChatHistory(
            "game2",
            2L,
            10002L,
            ChatHistoryReq.newBuilder().setChannel(ChatChannel.ChatChannelPrivate).setTargetUsername("Alice").build(),
        )
        assertEquals(1, pmHist.response.messagesCount)
        assertEquals("私聊测试", pmHist.response.getMessages(0).content)

        // 跨 Game 同名顶号双踢
        game1Events.clear()
        val dupAlice = callLogin("game2", 99L, 10001L, "Alice")
        assertEquals(ErrorCode.ErrDuplicateLoginConflict, dupAlice.response.code)
        assertTrue(dupAlice.kickConnection)
        assertFalse(dupAlice.bindSession)

        // 等待异步 Cluster.postGameByName 投递完成
        repeat(20) {
            if (game1Events.any { it.kicked && it.sessionId == 1L && it.msgId == MsgId.MsgAccountLogoutPush }) {
                return@repeat
            }
            delay(50)
        }
        val oldKick = game1Events.firstOrNull { it.kicked && it.sessionId == 1L && it.msgId == MsgId.MsgAccountLogoutPush }
        assertTrue(oldKick != null, "旧连接应收到顶号冲突踢出通知")
        assertEquals(LogoutReason.LogoutDuplicateConflict, AccountLogoutPush.parseFrom(oldKick.body).reason)

        // Bob 离开后自建群聊依然保留（不销毁，支持持久化与重启恢复）
        assertEquals(ErrorCode.ErrOk, callRoomLeave("game2", 2L, 10002L, roomId).response.code)
        val snap = checkNotNull(actorManager.callProto<CenterActorId, CenterSnapshotAsk, CenterSnapshotAnswer>(CenterActorId, CenterSnapshotAsk.getDefaultInstance()))
        assertEquals(listOf("Bob"), snap.onlineUsernamesList)
        assertEquals(listOf(cfg.lobbyRoomName, "技术茶馆"), snap.roomNamesList)

        // game2 下线后清空 Bob
        actorManager.callProto<CenterActorId, CenterGameOfflineAsk, chat.rpc.proto.CenterGameOfflineAnswer>(
            CenterActorId,
            CenterGameOfflineAsk.newBuilder().setGameId("game2").build(),
        )
        val snapAfter = checkNotNull(actorManager.callProto<CenterActorId, CenterSnapshotAsk, CenterSnapshotAnswer>(CenterActorId, CenterSnapshotAsk.getDefaultInstance()))
        assertTrue(snapAfter.onlineUsernamesList.isEmpty())
        }
    }

    @Test
    fun `group admin notice kick friend groups and text moments`() {
        runBlocking {
            val cfg = GlobalConfigModule.global

            assertEquals(ErrorCode.ErrOk, callLogin("game1", 10L, 20001L, "Alice").response.code)
            assertEquals(ErrorCode.ErrOk, callLogin("game2", 20L, 20002L, "Bob").response.code)
            assertEquals(ErrorCode.ErrOk, callLogin("game2", 30L, 20003L, "Charlie").response.code)

            // 创建群聊：Alice 为群主，Bob & Charlie 加入
            val created = callRoomCreate("game1", 10L, 20001L, "架构讨论群")
            assertEquals(ErrorCode.ErrOk, created.response.code)
            val roomId = created.response.room.roomId
            assertEquals(ErrorCode.ErrOk, callRoomJoin("game2", 20L, 20002L, roomId).response.code)
            assertEquals(ErrorCode.ErrOk, callRoomJoin("game2", 30L, 20003L, roomId).response.code)

            // 普通成员 Bob 修改公告应被拒绝
            val deniedNotice = checkNotNull(
                actorManager.callProto<CenterActorId, CenterRoomUpdateNoticeAsk, CenterRoomUpdateNoticeAnswer>(
                    CenterActorId,
                    CenterRoomUpdateNoticeAsk.newBuilder()
                        .setGameId("game2").setSessionId(20L).setPlayerId(20002L)
                        .setRequest(RoomUpdateNoticeReq.newBuilder().setRoomId(roomId).setNotice("违规公告"))
                        .build(),
                ),
            )
            assertEquals(ErrorCode.ErrNoPermission, deniedNotice.response.code)

            // 群主 Alice 任命 Bob 为管理员
            val setAdmin = checkNotNull(
                actorManager.callProto<CenterActorId, CenterRoomSetRoleAsk, CenterRoomSetRoleAnswer>(
                    CenterActorId,
                    CenterRoomSetRoleAsk.newBuilder()
                        .setGameId("game1").setSessionId(10L).setPlayerId(20001L)
                        .setRequest(RoomSetRoleReq.newBuilder().setRoomId(roomId).setTargetPlayerId(20002L).setRole(RoomRole.RoomRoleAdmin))
                        .build(),
                ),
            )
            assertEquals(ErrorCode.ErrOk, setAdmin.response.code)

            // 管理员 Bob 修改群公告成功，并踢出 Charlie
            val okNotice = checkNotNull(
                actorManager.callProto<CenterActorId, CenterRoomUpdateNoticeAsk, CenterRoomUpdateNoticeAnswer>(
                    CenterActorId,
                    CenterRoomUpdateNoticeAsk.newBuilder()
                        .setGameId("game2").setSessionId(20L).setPlayerId(20002L)
                        .setRequest(RoomUpdateNoticeReq.newBuilder().setRoomId(roomId).setNotice("每周五晚八点同步进度"))
                        .build(),
                ),
            )
            assertEquals(ErrorCode.ErrOk, okNotice.response.code)
            assertEquals("每周五晚八点同步进度", okNotice.response.room.notice)

            val kickCharlie = checkNotNull(
                actorManager.callProto<CenterActorId, CenterRoomKickAsk, CenterRoomKickAnswer>(
                    CenterActorId,
                    CenterRoomKickAsk.newBuilder()
                        .setGameId("game2").setSessionId(20L).setPlayerId(20002L)
                        .setRequest(RoomKickReq.newBuilder().setRoomId(roomId).setTargetPlayerId(20003L))
                        .build(),
                ),
            )
            assertEquals(ErrorCode.ErrOk, kickCharlie.response.code)

            val membersResp = checkNotNull(
                actorManager.callProto<CenterActorId, CenterRoomMembersAsk, CenterRoomMembersAnswer>(
                    CenterActorId,
                    CenterRoomMembersAsk.newBuilder()
                        .setGameId("game1").setSessionId(10L).setPlayerId(20001L)
                        .setRequest(RoomMembersReq.newBuilder().setRoomId(roomId))
                        .build(),
                ),
            )
            assertEquals(2, membersResp.response.membersCount)
            assertEquals(RoomRole.RoomRoleOwner, membersResp.response.getMembers(0).role)
            assertEquals(RoomRole.RoomRoleAdmin, membersResp.response.getMembers(1).role)

            // 好友申请、同意、分组管理
            val applyResp = checkNotNull(
                actorManager.callProto<CenterActorId, CenterFriendApplyAsk, CenterFriendApplyAnswer>(
                    CenterActorId,
                    CenterFriendApplyAsk.newBuilder()
                        .setGameId("game1").setSessionId(10L).setPlayerId(20001L)
                        .setRequest(FriendApplyReq.newBuilder().setTargetUsername("Bob").setRemark("加个好友"))
                        .build(),
                ),
            )
            assertEquals(ErrorCode.ErrOk, applyResp.response.code)

            val bobData = checkNotNull(
                actorManager.callProto<CenterActorId, CenterFriendDataAsk, CenterFriendDataAnswer>(
                    CenterActorId,
                    CenterFriendDataAsk.newBuilder().setGameId("game2").setSessionId(20L).setPlayerId(20002L).build(),
                ),
            )
            assertEquals(1, bobData.response.incomingAppliesCount)
            val applyFromPlayerId = bobData.response.getIncomingApplies(0).fromPlayerId
            assertEquals(20001L, applyFromPlayerId)

            val acceptResp = checkNotNull(
                actorManager.callProto<CenterActorId, CenterFriendHandleApplyAsk, CenterFriendHandleApplyAnswer>(
                    CenterActorId,
                    CenterFriendHandleApplyAsk.newBuilder()
                        .setGameId("game2").setSessionId(20L).setPlayerId(20002L)
                        .setRequest(FriendHandleApplyReq.newBuilder().setFromPlayerId(applyFromPlayerId).setAccept(true))
                        .build(),
                ),
            )
            assertEquals(ErrorCode.ErrOk, acceptResp.response.code)

            // Alice 创建好友分组 -> 移动 Bob -> 重命名 -> 删除（回退至默认分组）
            assertEquals(
                ErrorCode.ErrOk,
                checkNotNull(
                    actorManager.callProto<CenterActorId, CenterFriendGroupCreateAsk, CenterFriendGroupCreateAnswer>(
                        CenterActorId,
                        CenterFriendGroupCreateAsk.newBuilder()
                            .setGameId("game1").setSessionId(10L).setPlayerId(20001L)
                            .setRequest(FriendGroupCreateReq.newBuilder().setGroupName("核心团队"))
                            .build(),
                    ),
                ).response.code,
            )
            assertEquals(
                ErrorCode.ErrOk,
                checkNotNull(
                    actorManager.callProto<CenterActorId, CenterFriendMoveGroupAsk, CenterFriendMoveGroupAnswer>(
                        CenterActorId,
                        CenterFriendMoveGroupAsk.newBuilder()
                            .setGameId("game1").setSessionId(10L).setPlayerId(20001L)
                            .setRequest(FriendMoveGroupReq.newBuilder().setTargetPlayerId(20002L).setTargetGroupName("核心团队"))
                            .build(),
                    ),
                ).response.code,
            )
            assertEquals(
                ErrorCode.ErrOk,
                checkNotNull(
                    actorManager.callProto<CenterActorId, CenterFriendGroupRenameAsk, CenterFriendGroupRenameAnswer>(
                        CenterActorId,
                        CenterFriendGroupRenameAsk.newBuilder()
                            .setGameId("game1").setSessionId(10L).setPlayerId(20001L)
                            .setRequest(FriendGroupRenameReq.newBuilder().setOldName("核心团队").setNewName("铁哥们"))
                            .build(),
                    ),
                ).response.code,
            )
            val aliceFriends1 = checkNotNull(
                actorManager.callProto<CenterActorId, CenterFriendDataAsk, CenterFriendDataAnswer>(
                    CenterActorId,
                    CenterFriendDataAsk.newBuilder().setGameId("game1").setSessionId(10L).setPlayerId(20001L).build(),
                ),
            )
            assertEquals("铁哥们", aliceFriends1.response.getFriends(0).groupName)

            assertEquals(
                ErrorCode.ErrOk,
                checkNotNull(
                    actorManager.callProto<CenterActorId, CenterFriendGroupDeleteAsk, CenterFriendGroupDeleteAnswer>(
                        CenterActorId,
                        CenterFriendGroupDeleteAsk.newBuilder()
                            .setGameId("game1").setSessionId(10L).setPlayerId(20001L)
                            .setRequest(FriendGroupDeleteReq.newBuilder().setGroupName("铁哥们"))
                            .build(),
                    ),
                ).response.code,
            )
            val aliceFriends2 = checkNotNull(
                actorManager.callProto<CenterActorId, CenterFriendDataAsk, CenterFriendDataAnswer>(
                    CenterActorId,
                    CenterFriendDataAsk.newBuilder().setGameId("game1").setSessionId(10L).setPlayerId(20001L).build(),
                ),
            )
            assertEquals(cfg.defaultFriendGroupName, aliceFriends2.response.getFriends(0).groupName)

            // 好友朋友圈（纯文字）：Alice 发布 -> 好友 Bob 可见并点赞评论 -> 非好友 Charlie 不可见 -> Alice 删除
            val pubResp = checkNotNull(
                actorManager.callProto<CenterActorId, CenterMomentPublishAsk, CenterMomentPublishAnswer>(
                    CenterActorId,
                    CenterMomentPublishAsk.newBuilder()
                        .setGameId("game1").setSessionId(10L).setPlayerId(20001L)
                        .setRequest(MomentPublishReq.newBuilder().setContent("今天分布式聊天室上线啦！"))
                        .build(),
                ),
            )
            assertEquals(ErrorCode.ErrOk, pubResp.response.code)
            val postId = pubResp.response.post.postId

            val bobFeed = checkNotNull(
                actorManager.callProto<CenterActorId, CenterMomentFeedAsk, CenterMomentFeedAnswer>(
                    CenterActorId,
                    CenterMomentFeedAsk.newBuilder()
                        .setGameId("game2").setSessionId(20L).setPlayerId(20002L)
                        .setRequest(MomentFeedReq.newBuilder().setLimit(50))
                        .build(),
                ),
            )
            assertEquals(1, bobFeed.response.postsCount)
            assertEquals("今天分布式聊天室上线啦！", bobFeed.response.getPosts(0).content)

            val charlieFeed = checkNotNull(
                actorManager.callProto<CenterActorId, CenterMomentFeedAsk, CenterMomentFeedAnswer>(
                    CenterActorId,
                    CenterMomentFeedAsk.newBuilder()
                        .setGameId("game2").setSessionId(30L).setPlayerId(20003L)
                        .setRequest(MomentFeedReq.newBuilder().setLimit(50))
                        .build(),
                ),
            )
            assertEquals(0, charlieFeed.response.postsCount)

            val likeResp = checkNotNull(
                actorManager.callProto<CenterActorId, CenterMomentLikeAsk, CenterMomentLikeAnswer>(
                    CenterActorId,
                    CenterMomentLikeAsk.newBuilder()
                        .setGameId("game2").setSessionId(20L).setPlayerId(20002L)
                        .setRequest(MomentLikeReq.newBuilder().setPostId(postId))
                        .build(),
                ),
            )
            assertEquals(listOf("Bob"), likeResp.response.post.likedUsernamesList)
            assertEquals(listOf(20002L), likeResp.response.post.likedPlayerIdsList)

            val commentResp = checkNotNull(
                actorManager.callProto<CenterActorId, CenterMomentCommentAsk, CenterMomentCommentAnswer>(
                    CenterActorId,
                    CenterMomentCommentAsk.newBuilder()
                        .setGameId("game2").setSessionId(20L).setPlayerId(20002L)
                        .setRequest(MomentCommentReq.newBuilder().setPostId(postId).setContent("太酷了！"))
                        .build(),
                ),
            )
            assertEquals(1, commentResp.response.post.commentsCount)
            assertEquals("太酷了！", commentResp.response.post.getComments(0).content)

            val delResp = checkNotNull(
                actorManager.callProto<CenterActorId, CenterMomentDeleteAsk, CenterMomentDeleteAnswer>(
                    CenterActorId,
                    CenterMomentDeleteAsk.newBuilder()
                        .setGameId("game1").setSessionId(10L).setPlayerId(20001L)
                        .setRequest(MomentDeleteReq.newBuilder().setPostId(postId))
                        .build(),
                ),
            )
            assertEquals(ErrorCode.ErrOk, delResp.response.code)
        }
    }

    @Test
    fun `offline private message is persisted and visible after target logs back in`() {
        runBlocking {
            assertEquals(ErrorCode.ErrOk, callLogin("game1", 101L, 30001L, "Alice").response.code)
            assertEquals(ErrorCode.ErrOk, callLogin("game2", 102L, 30002L, "Bob").response.code)

            // Bob 主动下线
            val bobLogout = checkNotNull(
                actorManager.callProto<CenterActorId, CenterLogoutAsk, CenterLogoutAnswer>(
                    CenterActorId,
                    CenterLogoutAsk.newBuilder()
                        .setGameId("game2")
                        .setSessionId(102L)
                        .setPlayerId(30002L)
                        .build(),
                ),
            )
            assertEquals(ErrorCode.ErrOk, bobLogout.response.code)

            // Alice 向离线用户 Bob 发送离线私聊消息
            val offlineSend = callChatSend(
                "game1",
                101L,
                30001L,
                ChatSendReq.newBuilder()
                    .setChannel(ChatChannel.ChatChannelPrivate)
                    .setTargetUsername("Bob")
                    .setContent("你离线时给你发的消息")
                    .build(),
            )
            assertEquals(ErrorCode.ErrOk, offlineSend.response.code)
            assertEquals(30002L, offlineSend.response.chatMessage.targetPlayerId)
            assertEquals("Bob", offlineSend.response.chatMessage.targetUsername)
            assertEquals("你离线时给你发的消息", offlineSend.response.chatMessage.content)

            // 向不存在的用户发送私聊应拒绝
            val unknownSend = callChatSend(
                "game1",
                101L,
                30001L,
                ChatSendReq.newBuilder()
                    .setChannel(ChatChannel.ChatChannelPrivate)
                    .setTargetUsername("GhostUser")
                    .setContent("hello")
                    .build(),
            )
            assertEquals(ErrorCode.ErrTargetPlayerOffline, unknownSend.response.code)

            // Bob 重新上线：登录响应的 recentPrivatePeers 包含 Alice，且可拉取离线消息
            val bobRelogin = callLogin("game2", 103L, 30002L, "Bob")
            assertEquals(ErrorCode.ErrOk, bobRelogin.response.code)
            assertTrue(bobRelogin.response.recentPrivatePeersList.contains("Alice"))

            val bobHist = callChatHistory(
                "game2",
                103L,
                30002L,
                ChatHistoryReq.newBuilder()
                    .setChannel(ChatChannel.ChatChannelPrivate)
                    .setTargetUsername("Alice")
                    .build(),
            )
            assertEquals(ErrorCode.ErrOk, bobHist.response.code)
            assertEquals(1, bobHist.response.messagesCount)
            assertEquals("你离线时给你发的消息", bobHist.response.getMessages(0).content)
        }
    }

    private suspend fun callLogin(gameId: String, sessionId: Long, playerId: Long, name: String): CenterLoginAnswer {
        return checkNotNull(
            actorManager.callProto(
                CenterActorId,
                CenterLoginAsk.newBuilder()
                    .setGameId(gameId)
                    .setSessionId(sessionId)
                    .setAccountId("LoginDebug_$name")
                    .setPlayerId(playerId)
                    .setRequest(LoginReq.newBuilder().setLoginType(LoginType.LoginDebug).setLoginName(name))
                    .build(),
            ),
        )
    }

    private suspend fun callRoomCreate(gameId: String, sessionId: Long, playerId: Long, roomName: String): CenterRoomCreateAnswer {
        return checkNotNull(
            actorManager.callProto(
                CenterActorId,
                CenterRoomCreateAsk.newBuilder()
                    .setGameId(gameId)
                    .setSessionId(sessionId)
                    .setPlayerId(playerId)
                    .setRequest(RoomCreateReq.newBuilder().setRoomName(roomName))
                    .build(),
            ),
        )
    }

    private suspend fun callRoomJoin(gameId: String, sessionId: Long, playerId: Long, roomId: Long): CenterRoomJoinAnswer {
        return checkNotNull(
            actorManager.callProto(
                CenterActorId,
                CenterRoomJoinAsk.newBuilder()
                    .setGameId(gameId)
                    .setSessionId(sessionId)
                    .setPlayerId(playerId)
                    .setRequest(RoomJoinReq.newBuilder().setRoomId(roomId))
                    .build(),
            ),
        )
    }

    private suspend fun callRoomLeave(gameId: String, sessionId: Long, playerId: Long, roomId: Long): CenterRoomLeaveAnswer {
        return checkNotNull(
            actorManager.callProto(
                CenterActorId,
                CenterRoomLeaveAsk.newBuilder()
                    .setGameId(gameId)
                    .setSessionId(sessionId)
                    .setPlayerId(playerId)
                    .setRequest(RoomLeaveReq.newBuilder().setRoomId(roomId))
                    .build(),
            ),
        )
    }

    private suspend fun callChatSend(gameId: String, sessionId: Long, playerId: Long, req: ChatSendReq): CenterChatSendAnswer {
        return checkNotNull(
            actorManager.callProto(
                CenterActorId,
                CenterChatSendAsk.newBuilder()
                    .setGameId(gameId)
                    .setSessionId(sessionId)
                    .setPlayerId(playerId)
                    .setRequest(req)
                    .build(),
            ),
        )
    }

    private suspend fun callChatHistory(gameId: String, sessionId: Long, playerId: Long, req: ChatHistoryReq): CenterChatHistoryAnswer {
        return checkNotNull(
            actorManager.callProto(
                CenterActorId,
                CenterChatHistoryAsk.newBuilder()
                    .setGameId(gameId)
                    .setSessionId(sessionId)
                    .setPlayerId(playerId)
                    .setRequest(req)
                    .build(),
            ),
        )
    }
}
