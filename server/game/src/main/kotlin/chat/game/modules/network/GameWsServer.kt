package chat.game.modules.network

import chat.common.modules.config.module.GlobalConfigModule
import chat.common.netty.CryptServerCodec
import chat.common.netty.WebSocketFrameCodec
import chat.common.service.SingletonFactory
import chat.game.modules.session.SessionService
import chat.proto.ClientMsg
import io.github.oshai.kotlinlogging.KotlinLogging
import io.netty.bootstrap.ServerBootstrap
import io.netty.channel.Channel
import io.netty.channel.ChannelInitializer
import io.netty.channel.ChannelOption
import io.netty.channel.nio.NioEventLoopGroup
import io.netty.channel.socket.SocketChannel
import io.netty.channel.socket.nio.NioServerSocketChannel
import io.netty.handler.codec.http.HttpObjectAggregator
import io.netty.handler.codec.http.HttpServerCodec
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler
import io.netty.handler.codec.protobuf.ProtobufDecoder
import io.netty.handler.codec.protobuf.ProtobufEncoder
import io.netty.handler.codec.protobuf.ProtobufVarint32FrameDecoder
import io.netty.handler.codec.protobuf.ProtobufVarint32LengthFieldPrepender
import io.netty.handler.timeout.ReadTimeoutHandler
import io.netty.handler.timeout.WriteTimeoutHandler
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicLong

private val logger = KotlinLogging.logger {}

/**
 * Game 节点 Netty WebSocket 服务端（Pipeline 顺序严格对齐 SimpleKtActor）。
 */
class GameWsServer(
    private val port: Int,
    private val wsPath: String = "/ws",
) {
    private val bossGroup = NioEventLoopGroup(1)
    private val workerGroup = NioEventLoopGroup()
    private val sessionIdGen = AtomicLong(1L)
    private var serverChannel: Channel? = null

    val boundPort: Int
        get() = (serverChannel?.localAddress() as? InetSocketAddress)?.port ?: port

    fun start() {
        val cfg = GlobalConfigModule.global
        val sessionService = SingletonFactory.getInst(SessionService::class.java)
        val bootstrap = ServerBootstrap()
            .group(bossGroup, workerGroup)
            .channel(NioServerSocketChannel::class.java)
            .childOption(ChannelOption.TCP_NODELAY, true)
            .childOption(ChannelOption.SO_KEEPALIVE, true)
            .childHandler(object : ChannelInitializer<SocketChannel>() {
                override fun initChannel(ch: SocketChannel) {
                    val sessionId = sessionIdGen.getAndIncrement()
                    val p = ch.pipeline()
                    p.addLast("httpCodec", HttpServerCodec())
                    p.addLast("httpAggregator", HttpObjectAggregator(65536))
                    p.addLast("wsProtocol", WebSocketServerProtocolHandler(wsPath, null, true, 65536))
                    p.addLast("wsFrameCodec", WebSocketFrameCodec())
                    p.addLast("readTimeout", ReadTimeoutHandler(cfg.wsReadTimeoutSec))
                    p.addLast("writeTimeout", WriteTimeoutHandler(cfg.wsWriteTimeoutSec))
                    p.addLast("varint32Decoder", ProtobufVarint32FrameDecoder())
                    p.addLast("varint32Encoder", ProtobufVarint32LengthFieldPrepender())
                    p.addLast("cryptCodec", CryptServerCodec())
                    p.addLast("protoDecoder", ProtobufDecoder(ClientMsg.getDefaultInstance()))
                    p.addLast("protoEncoder", ProtobufEncoder())
                    p.addLast("gameHandler", GameClientHandler(sessionId, sessionService))
                }
            })

        serverChannel = bootstrap.bind(port).sync().channel()
        logger.info { "Game WebSocket 服务监听启动成功: port=$boundPort, path=$wsPath" }
    }

    fun stop() {
        serverChannel?.close()?.syncUninterruptibly()
        serverChannel = null
        workerGroup.shutdownGracefully().syncUninterruptibly()
        bossGroup.shutdownGracefully().syncUninterruptibly()
        logger.info { "Game WebSocket 服务已停止" }
    }
}
