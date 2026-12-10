package chat.game

import chat.center.modules.center.rpc.CenterRpcServiceImpl
import chat.common.config.MongoYamlConfig
import chat.common.config.NodeKind
import chat.common.constant.PackageConstant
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
import chat.game.modules.network.GameWsServer
import chat.game.modules.rpc.GameRpcServiceImpl
import chat.game.modules.session.SessionService
import chat.proto.AccountLogoutPush
import chat.proto.ChatChannel
import chat.proto.ChatMessagePush
import chat.proto.ChatSendReq
import chat.proto.ChatSendResp
import chat.proto.ClientMsg
import chat.proto.ErrorCode
import chat.proto.HeartBeatReq
import chat.proto.HeartBeatResp
import chat.proto.LoginReq
import chat.proto.LoginResp
import chat.proto.LoginType
import chat.proto.LogoutReason
import chat.proto.MsgId
import chat.server.modules.room.rpc.ChatRoomRpcServiceImpl
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import io.netty.bootstrap.Bootstrap
import io.netty.buffer.ByteBuf
import io.netty.buffer.Unpooled
import io.netty.channel.Channel
import io.netty.channel.ChannelHandlerContext
import io.netty.channel.ChannelInitializer
import io.netty.channel.SimpleChannelInboundHandler
import io.netty.channel.nio.NioEventLoopGroup
import io.netty.channel.socket.SocketChannel
import io.netty.channel.socket.nio.NioSocketChannel
import io.netty.handler.codec.http.DefaultHttpHeaders
import io.netty.handler.codec.http.HttpClientCodec
import io.netty.handler.codec.http.HttpObjectAggregator
import io.netty.handler.codec.http.websocketx.BinaryWebSocketFrame
import io.netty.handler.codec.http.websocketx.WebSocketClientHandshakerFactory
import io.netty.handler.codec.http.websocketx.WebSocketClientProtocolHandler
import io.netty.handler.codec.http.websocketx.WebSocketVersion
import io.netty.handler.codec.protobuf.ProtobufVarint32FrameDecoder
import io.netty.handler.codec.protobuf.ProtobufVarint32LengthFieldPrepender
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assumptions
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GameChatIntegrationTest {
    private var testDatabase: MongoDatabase? = null

    @AfterTest
    fun tearDown() {
        runBlocking {
            NacosServiceDiscovery.clearForTest()
            RpcClient.closeAll()
            ServiceLifecycle.shutdown()
            try {
                testDatabase?.drop()
            } finally {
                testDatabase = null
                Mongo.close()
            }
        }
    }

    @Test
    fun `full 3-Actor Game plus Center plus ChatRoom end-to-end encrypted WebSocket flow`() {
        runBlocking {
            val envMongoUri = System.getenv("CHAT_TEST_MONGO_URI")
            val mongoUri = if (!envMongoUri.isNullOrBlank()) {
                envMongoUri
            } else {
                "mongodb://127.0.0.1:37017"
            }
            Assumptions.assumeTrue(isMongoReachable(mongoUri), "跳过集成测试：MongoDB 不可达 ($mongoUri)")

            Mongo.init(MongoYamlConfig(uri = mongoUri, database = "chat_game_test_${UUID.randomUUID().toString().replace("-", "").take(12)}"))
            val database = Mongo.getDatabase()
            testDatabase = database
            Db.start(database)

            ServiceLifecycle.init(
            PackageConstant.COMMON_SERVICES,
            PackageConstant.CENTER_SERVICES,
            PackageConstant.CHAT_SERVICES,
            PackageConstant.GAME_SERVICES,
        )
            ServiceLifecycle.start()

            val centerPort = ServerSocket(0).use { it.localPort }
            val chatPort = ServerSocket(0).use { it.localPort }
            val gameRpcPort = ServerSocket(0).use { it.localPort }
            val wsPort = ServerSocket(0).use { it.localPort }

            SingletonFactory.getInst(SessionService::class.java).configureGameId("game1")

            NacosServiceDiscovery.overrideNodesForTest(
                NodeKind.center,
                listOf(NodeInfo(NodeKind.center, NodeId(1), "127.0.0.1", centerPort, "127.0.0.1", 0, 0, 1L, "center1")),
            )
            NacosServiceDiscovery.overrideNodesForTest(
                NodeKind.chat,
                listOf(NodeInfo(NodeKind.chat, NodeId(1), "127.0.0.1", chatPort, "127.0.0.1", 0, 0, 1L, "chat1")),
            )
            NacosServiceDiscovery.overrideNodesForTest(
                NodeKind.game,
                listOf(NodeInfo(NodeKind.game, NodeId(1), "127.0.0.1", gameRpcPort, "127.0.0.1", wsPort, 0, 1L, "game1")),
            )

            val centerServer = NettyServerBuilder.forPort(centerPort)
                .addService(SingletonFactory.getInst(CenterRpcServiceImpl::class.java))
                .build()
                .start()
            val chatServer = NettyServerBuilder.forPort(chatPort)
                .addService(SingletonFactory.getInst(ChatRoomRpcServiceImpl::class.java))
                .build()
                .start()
            val gameRpcServer = NettyServerBuilder.forPort(gameRpcPort)
                .addService(SingletonFactory.getInst(GameRpcServiceImpl::class.java))
                .build()
                .start()
            val wsServer = GameWsServer(wsPort, "/ws")
            wsServer.start()

            val clientGroup = NioEventLoopGroup(2)
            var clientA: TestWsClient? = null
            var clientB: TestWsClient? = null
            var clientDup: TestWsClient? = null
            try {
                clientA = TestWsClient(clientGroup, wsPort).connectAndHandshake()
                clientB = TestWsClient(clientGroup, wsPort).connectAndHandshake()

                // 心跳测试（SessionActor -> MsgHeartBeatHandler 直接响应）
                clientA.send(MsgId.MsgHeartBeatReq, HeartBeatReq.newBuilder().setClientTime(12345L).build().toByteArray())
                val hbResp = HeartBeatResp.parseFrom(clientA.awaitMsg(MsgId.MsgHeartBeatResp).body)
                assertEquals(12345L, hbResp.clientTime)
                assertTrue(hbResp.serverTime > 0L)

                // LoginType + loginName 三级 Actor 登录
                clientA.send(
                    MsgId.MsgLoginReq,
                    LoginReq.newBuilder().setLoginType(LoginType.LoginDebug).setLoginName("Alice").build().toByteArray(),
                )
                val loginA = LoginResp.parseFrom(clientA.awaitMsg(MsgId.MsgLoginResp).body)
                assertEquals(ErrorCode.ErrOk, loginA.code)
                assertEquals("LoginDebug_Alice", loginA.accountId)

                clientB.send(
                    MsgId.MsgLoginReq,
                    LoginReq.newBuilder().setLoginType(LoginType.LoginDebug).setLoginName("Bob").build().toByteArray(),
                )
                val loginB = LoginResp.parseFrom(clientB.awaitMsg(MsgId.MsgLoginResp).body)
                assertEquals(ErrorCode.ErrOk, loginB.code)

                // Alice 在公共大厅发言 -> PlayerActor -> MsgChatSendHandler -> Center -> ChatRoomActor -> Bob 收到实时推送
                clientA.send(
                    MsgId.MsgChatSendReq,
                    ChatSendReq.newBuilder()
                        .setChannel(ChatChannel.ChatChannelRoom)
                        .setRoomId(1L)
                        .setContent("大家好，三级 Actor + Center + Chat 广播测试！")
                        .build()
                        .toByteArray(),
                )
                val sendResp = ChatSendResp.parseFrom(clientA.awaitMsg(MsgId.MsgChatSendResp).body)
                assertEquals(ErrorCode.ErrOk, sendResp.code)

                val bobPush = ChatMessagePush.parseFrom(clientB.awaitMsg(MsgId.MsgChatMessagePush).body)
                assertEquals("Alice", bobPush.chatMessage.senderName)
                assertEquals("大家好，三级 Actor + Center + Chat 广播测试！", bobPush.chatMessage.content)

                // 同名 Alice 再次登录 -> 顶号双踢
                clientDup = TestWsClient(clientGroup, wsPort).connectAndHandshake()
                clientDup.send(
                    MsgId.MsgLoginReq,
                    LoginReq.newBuilder().setLoginType(LoginType.LoginDebug).setLoginName("Alice").build().toByteArray(),
                )
                val dupResp = LoginResp.parseFrom(clientDup.awaitMsg(MsgId.MsgLoginResp).body)
                assertEquals(ErrorCode.ErrDuplicateLoginConflict, dupResp.code)

                val oldKick = AccountLogoutPush.parseFrom(clientA.awaitMsg(MsgId.MsgAccountLogoutPush).body)
                assertEquals(LogoutReason.LogoutDuplicateConflict, oldKick.reason)
            } finally {
                clientA?.close()
                clientB?.close()
                clientDup?.close()
                clientGroup.shutdownGracefully().syncUninterruptibly()
                wsServer.stop()
                gameRpcServer.shutdownNow()
                chatServer.shutdownNow()
                centerServer.shutdownNow()
            }
        }
    }

    private class TestWsClient(
        private val group: NioEventLoopGroup,
        private val port: Int,
    ) {
        private val keyPair = createRsaKeyPair()
        private val handshakeReady = CompletableFuture<Unit>()
        private val received = LinkedBlockingQueue<ClientMsg>()
        private var channel: Channel? = null

        @Volatile
        private var aesEnc: Cipher? = null

        @Volatile
        private var aesDec: Cipher? = null

        fun connectAndHandshake(): TestWsClient {
            val uri = URI("ws://127.0.0.1:$port/ws")
            val handshaker = WebSocketClientHandshakerFactory.newHandshaker(
                uri,
                WebSocketVersion.V13,
                null,
                true,
                DefaultHttpHeaders(),
            )
            val bootstrap = Bootstrap()
                .group(group)
                .channel(NioSocketChannel::class.java)
                .handler(object : ChannelInitializer<SocketChannel>() {
                    override fun initChannel(ch: SocketChannel) {
                        val p = ch.pipeline()
                        p.addLast(HttpClientCodec())
                        p.addLast(HttpObjectAggregator(65536))
                        p.addLast(WebSocketClientProtocolHandler(handshaker))
                        p.addLast(object : SimpleChannelInboundHandler<BinaryWebSocketFrame>() {
                            override fun userEventTriggered(ctx: ChannelHandlerContext, evt: Any) {
                                if (evt == WebSocketClientProtocolHandler.ClientHandshakeStateEvent.HANDSHAKE_COMPLETE) {
                                    ctx.writeAndFlush(BinaryWebSocketFrame(wrapVarint32(keyPair.public.encoded)))
                                }
                                super.userEventTriggered(ctx, evt)
                            }

                            override fun channelRead0(ctx: ChannelHandlerContext, msg: BinaryWebSocketFrame) {
                                ctx.fireChannelRead(msg.content().retain())
                            }
                        })
                        p.addLast(ProtobufVarint32FrameDecoder())
                        p.addLast(ProtobufVarint32LengthFieldPrepender())
                        p.addLast(object : SimpleChannelInboundHandler<ByteBuf>() {
                            override fun channelRead0(ctx: ChannelHandlerContext, msg: ByteBuf) {
                                val bytes = ByteArray(msg.readableBytes())
                                msg.readBytes(bytes)
                                val dec = aesDec
                                if (dec == null) {
                                    val rsa = Cipher.getInstance("RSA/ECB/PKCS1Padding")
                                    rsa.init(Cipher.DECRYPT_MODE, keyPair.private)
                                    val rawKey = rsa.doFinal(bytes)
                                    val spec = SecretKeySpec(rawKey, "AES")
                                    val encCipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
                                    encCipher.init(Cipher.ENCRYPT_MODE, spec)
                                    aesEnc = encCipher
                                    val decCipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
                                    decCipher.init(Cipher.DECRYPT_MODE, spec)
                                    aesDec = decCipher
                                    handshakeReady.complete(Unit)
                                } else {
                                    val plain = dec.doFinal(bytes)
                                    received.add(ClientMsg.parseFrom(plain))
                                }
                            }
                        })
                    }
                })
            channel = bootstrap.connect("127.0.0.1", port).sync().channel()
            handshakeReady.get(5, TimeUnit.SECONDS)
            return this
        }

        fun send(msgId: MsgId, body: ByteArray) {
            val packet = ClientMsg.newBuilder()
                .setMsgId(msgId)
                .setBody(com.google.protobuf.ByteString.copyFrom(body))
                .build()
                .toByteArray()
            val encrypted = aesEnc!!.doFinal(packet)
            channel!!.writeAndFlush(BinaryWebSocketFrame(wrapVarint32(encrypted))).sync()
        }

        fun awaitMsg(expected: MsgId): ClientMsg {
            val deadline = System.currentTimeMillis() + 5_000L
            while (System.currentTimeMillis() < deadline) {
                val msg = received.poll(200, TimeUnit.MILLISECONDS)
                if (msg == null) {
                    continue
                }
                if (msg.msgId == expected) {
                    return msg
                }
            }
            error("超时未收到预期消息: $expected")
        }

        fun close() {
            channel?.close()?.syncUninterruptibly()
        }

        private fun createRsaKeyPair(): KeyPair {
            val generator = KeyPairGenerator.getInstance("RSA")
            generator.initialize(1024)
            return generator.generateKeyPair()
        }

        private fun wrapVarint32(body: ByteArray): ByteBuf {
            val buf = Unpooled.buffer(body.size + 5)
            var value = body.size
            while (true) {
                if ((value and 0x7F.inv()) == 0) {
                    buf.writeByte(value)
                    break
                }
                buf.writeByte((value and 0x7F) or 0x80)
                value = value ushr 7
            }
            buf.writeBytes(body)
            return buf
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
        try {
            Socket().use { it.connect(InetSocketAddress(host, port), 800) }
            return true
        } catch (_: Exception) {
            return false
        }
    }
}
