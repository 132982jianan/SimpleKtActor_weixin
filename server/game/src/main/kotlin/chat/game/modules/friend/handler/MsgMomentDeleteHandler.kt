package chat.game.modules.friend.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.friend.FriendService
import chat.game.modules.player.model.Player
import chat.proto.MomentDeleteReq

/*
 功能：接收删除自己发布朋友圈的请求。
 */
class MsgMomentDeleteHandler : AbsPlayerRequestHandler<Player, MomentDeleteReq>() {
    private val friendService: FriendService
        get() = SingletonFactory.getInst(FriendService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: MomentDeleteReq) {
        friendService.handleMomentDelete(owner, request)
    }
}
