package chat.game.modules.friend.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.friend.FriendService
import chat.game.modules.player.model.Player
import chat.proto.MomentFeedReq

/*
 功能：接收拉取好友朋友圈动态列表的请求。
 */
class MsgMomentFeedHandler : AbsPlayerRequestHandler<Player, MomentFeedReq>() {
    private val friendService: FriendService
        get() = SingletonFactory.getInst(FriendService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: MomentFeedReq) {
        friendService.handleMomentFeed(owner, request)
    }
}
