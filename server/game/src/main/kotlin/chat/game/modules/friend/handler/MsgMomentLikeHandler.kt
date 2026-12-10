package chat.game.modules.friend.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.friend.FriendService
import chat.game.modules.player.model.Player
import chat.proto.MomentLikeReq

/*
 功能：接收点赞或取消点赞朋友圈的请求。
 */
class MsgMomentLikeHandler : AbsPlayerRequestHandler<Player, MomentLikeReq>() {
    private val friendService: FriendService
        get() = SingletonFactory.getInst(FriendService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: MomentLikeReq) {
        friendService.handleMomentLike(owner, request)
    }
}
