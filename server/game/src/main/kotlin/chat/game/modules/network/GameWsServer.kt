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
        get() {
            val address = serverChannel?.localAddress() as? InetSocketAddress
            if (address != null) {
                return address.port
            }
            return port
        }

    fun start() {
        // 1. 读取全局读写超时配置并获取 SessionService 单例
        val cfg = GlobalConfigModule.global
        val sessionService = SingletonFactory.getInst(SessionService::class.java)

        // 2. 配置 Netty ServerBootstrap 及客户端连接编解码 Pipeline
        val bootstrap = ServerBootstrap()
            .group(bossGroup, workerGroup)
            .channel(NioServerSocketChannel::class.java)
            .childOption(ChannelOption.TCP_NODELAY, true)
            .childOption(ChannelOption.SO_KEEPALIVE, true)
            .childHandler(object : ChannelInitializer<SocketChannel>() {
                override fun initChannel(ch: SocketChannel) {
                    val sessionId = sessionIdGen.getAndIncrement()
                    val p = ch.pipeline()
                    // 2.1 HTTP 握手升级与 WebSocket 二进制帧编解码
                    p.addLast("httpCodec", HttpServerCodec())
                    p.addLast("httpAggregator", HttpObjectAggregator(65536))
                    p.addLast("wsProtocol", WebSocketServerProtocolHandler(wsPath, null, true, 65536))
                    p.addLast("wsFrameCodec", WebSocketFrameCodec())
                    // 2.2 读写空闲超时检测
                    p.addLast("readTimeout", ReadTimeoutHandler(cfg.wsReadTimeoutSec))
                    p.addLast("writeTimeout", WriteTimeoutHandler(cfg.wsWriteTimeoutSec))
                    // 2.3 Varint32 拆粘包 -> RSA/AES 信道加解密 -> Protobuf ClientMsg 编解码 -> 业务接入
                    p.addLast("varint32Decoder", ProtobufVarint32FrameDecoder())
                    p.addLast("varint32Encoder", ProtobufVarint32LengthFieldPrepender())
                    p.addLast("cryptCodec", CryptServerCodec())
                    p.addLast("protoDecoder", ProtobufDecoder(ClientMsg.getDefaultInstance()))
                    p.addLast("protoEncoder", ProtobufEncoder())
                    p.addLast("gameHandler", GameClientHandler(sessionId, sessionService))
                }
            })

        // 3. 绑定监听端口并同步等待服务就绪
        serverChannel = bootstrap.bind(port).sync().channel()
        logger.info { "Game WebSocket 服务监听启动成功: port=$boundPort, path=$wsPath" }
    }

    fun stop() {
        // 1. 关闭服务端监听通道，停止接受新连接
        serverChannel?.close()?.syncUninterruptibly()
        serverChannel = null
        // 2. 优雅关闭 Worker 与 Boss 线程组释放 Netty 资源
        workerGroup.shutdownGracefully().syncUninterruptibly()
        bossGroup.shutdownGracefully().syncUninterruptibly()
        logger.info { "Game WebSocket 服务已停止" }
    }
}
