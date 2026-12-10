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
        // 1. 校验消息 ID 为合法客户端请求类型，过滤响应/推送或未知包
        if (!ClientMsgProtocol.isRequest(msg.msgId)) {
            logger.warn { "忽略非请求或未知客户端消息: session=$sessionId, msgId=${msg.msgIdValue}" }
            return
        }

        // 2. 将上行消息异步投递至 SessionActor 邮箱，不在 Netty IO 线程执行业务逻辑
        sessionService.postSessionActorClientMsg(
            sessionId,
            SessionClientMsgAsk.newBuilder()
                .setMsgId(msg.msgId)
                .setBody(msg.body)
                .build(),
        )
    }

    override fun exceptionCaught(ctx: ChannelHandlerContext, cause: Throwable) {
        // 1. 区分读写超时与其他网络异常并记录对应级别日志
        if (cause is ReadTimeoutException || cause is WriteTimeoutException) {
            logger.info { "客户端连接超时断开: session=$sessionId, cause=${cause::class.simpleName}" }
        } else {
            logger.warn(cause) { "客户端连接异常: session=$sessionId" }
        }

        // 2. 主动关闭异常连接，交由 channelInactive 触发会话清理
        ctx.close()
    }
}
