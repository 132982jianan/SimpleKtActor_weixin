package chat.game.modules.session.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.session.SessionService
import chat.game.modules.session.model.SessionActorState
import chat.proto.LoginReq

/*
 功能：接收客户端 LoginType + loginName 登录请求，在 SessionActor 内转发至 AccountActor。
 */
class MsgLoginHandler : AbsPlayerRequestHandler<SessionActorState, LoginReq>() {
    private val sessionService: SessionService
        get() = SingletonFactory.getInst(SessionService::class.java)

    override suspend fun handlePlayerRequest(owner: SessionActorState, request: LoginReq) {
        sessionService.handleLogin(owner, request)
    }
}
