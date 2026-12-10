package chat.game.modules.network

import chat.common.proto.ClientMsgProtocol
import chat.game.modules.session.SessionService
import chat.proto.ClientMsg
import chat.rpc.proto.SessionClientMsgAsk
import io.github.oshai.kotlinlogging.KotlinLogging
import io.netty.channel.ChannelHandlerContext
import io.netty.channel.SimpleChannelInboundHandler
import io.netty.handler.timeout.ReadTimeoutException
import io.netty.handler.timeout.WriteTimeoutException

/*
 功能：Netty 客户端业务处理器（严格对齐 SimpleKtActor GameClientHandler）：
 仅将建连、断连与上行请求包投递给 SessionActor，绝不在 IO 线程做业务分发。
 */
class GameClientHandler(
    private val sessionId: Long,
    private val sessionService: SessionService,
) : SimpleChannelInboundHandler<ClientMsg>() {
    companion object {
        private val logger = KotlinLogging.logger {}
    }

    override fun channelActive(ctx: ChannelHandlerContext) {
        sessionService.postSessionActorConnected(sessionId, ctx.channel())
    }

    override fun channelInactive(ctx: ChannelHandlerContext) {
        sessionService.postSessionActorDisconnected(sessionId, "ws-closed")
    }

    override fun channelRead0(ctx: ChannelHandlerContext, msg: ClientMsg) {
        if (!ClientMsgProtocol.isRequest(msg.msgId)) {
            logger.warn { "忽略非请求或未知客户端消息: session=$sessionId, msgId=${msg.msgIdValue}" }
            return
        }
        sessionService.postSessionActorClientMsg(
            sessionId,
            SessionClientMsgAsk.newBuilder()
                .setMsgId(msg.msgId)
                .setBody(msg.body)
                .build(),
        )
    }

    override fun exceptionCaught(ctx: ChannelHandlerContext, cause: Throwable) {
        if (cause is ReadTimeoutException || cause is WriteTimeoutException) {
            logger.info { "客户端连接超时断开: session=$sessionId, cause=${cause::class.simpleName}" }
        } else {
            logger.warn(cause) { "客户端连接异常: session=$sessionId" }
        }
        ctx.close()
    }
}
