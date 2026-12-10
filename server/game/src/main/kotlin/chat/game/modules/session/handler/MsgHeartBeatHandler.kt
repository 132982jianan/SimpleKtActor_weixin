package chat.game.modules.session.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.session.SessionService
import chat.game.modules.session.model.SessionActorState
import chat.proto.HeartBeatReq

/*
 功能：接收客户端心跳请求，在 SessionActor 内直接响应，不穿透至 Center/Chat。
 */
class MsgHeartBeatHandler : AbsPlayerRequestHandler<SessionActorState, HeartBeatReq>() {
    private val sessionService: SessionService
        get() = SingletonFactory.getInst(SessionService::class.java)

    override suspend fun handlePlayerRequest(owner: SessionActorState, request: HeartBeatReq) {
        sessionService.handleHeartBeat(owner, request)
    }
}
