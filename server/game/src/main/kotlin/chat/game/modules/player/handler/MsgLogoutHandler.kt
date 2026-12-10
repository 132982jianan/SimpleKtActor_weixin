package chat.game.modules.player.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.player.PlayerService
import chat.game.modules.player.model.Player
import chat.proto.LogoutReq

/*
 功能：接收玩家主动退出登录请求。
 */
class MsgLogoutHandler : AbsPlayerRequestHandler<Player, LogoutReq>() {
    private val playerService: PlayerService
        get() = SingletonFactory.getInst(PlayerService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: LogoutReq) {
        playerService.handleLogoutReq(owner, request)
    }
}
