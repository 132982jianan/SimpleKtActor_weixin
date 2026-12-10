package chat.game.modules.rpc

import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.game.modules.session.SessionService
import chat.rpc.proto.GameBatchPushAnswer
import chat.rpc.proto.GameBatchPushAsk
import chat.rpc.proto.GameBroadcastAllAnswer
import chat.rpc.proto.GameBroadcastAllAsk
import chat.rpc.proto.GameKickSessionAnswer
import chat.rpc.proto.GameKickSessionAsk
import chat.rpc.proto.GamePushSessionAnswer
import chat.rpc.proto.GamePushSessionAsk
import chat.rpc.proto.GameRpcServiceGrpcKt

/**
 * Game 节点内部 gRPC 服务实现：
 * 接收 Center / Chat 下发的单播、批量推送、广播与顶号强制踢出，直接投递给本地 SessionActor。
 */
object GameRpcServiceImpl : GameRpcServiceGrpcKt.GameRpcServiceCoroutineImplBase(), IService {
    private val sessionService: SessionService
        get() = SingletonFactory.getInst(SessionService::class.java)

    /*
     功能：（Center/Chat -> Game.SessionActor）向单个指定在线会话投递下行客户端消息。
     */
    override suspend fun pushToSession(request: GamePushSessionAsk): GamePushSessionAnswer {
        val ok = sessionService.postPush(request.sessionId, request.msgId, request.body)
        return GamePushSessionAnswer.newBuilder().setOk(ok).build()
    }

    /*
     功能：（Center/Chat -> Game.SessionActor）按 Game 节点聚合向多个在线会话批量投递下行消息。
     */
    override suspend fun batchPush(request: GameBatchPushAsk): GameBatchPushAnswer {
        var delivered = 0
        for (sid in request.sessionIdsList) {
            if (sessionService.postPush(sid, request.msgId, request.body)) {
                delivered++
            }
        }
        return GameBatchPushAnswer.newBuilder().setDeliveredCount(delivered).build()
    }

    /*
     功能：（Center/Chat -> Game.SessionActor）向本 Game 全部在线会话广播下行消息。
     */
    override suspend fun broadcastAll(request: GameBroadcastAllAsk): GameBroadcastAllAnswer {
        val delivered = sessionService.broadcastPush(request.msgId, request.body)
        return GameBroadcastAllAnswer.newBuilder().setDeliveredCount(delivered).build()
    }

    /*
     功能：（Center.CenterActor -> Game.SessionActor）向指定会话下发顶号/登出通知并强制断开连接。
     */
    override suspend fun kickSession(request: GameKickSessionAsk): GameKickSessionAnswer {
        val ok = sessionService.postKick(request.sessionId, request.msgId, request.body, request.reason)
        return GameKickSessionAnswer.newBuilder().setOk(ok).build()
    }
}
