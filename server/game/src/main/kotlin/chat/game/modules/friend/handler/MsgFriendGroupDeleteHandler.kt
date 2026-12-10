package chat.game.modules.friend.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.friend.FriendService
import chat.game.modules.player.model.Player
import chat.proto.FriendGroupDeleteReq

/*
 功能：接收删除好友分组的请求。
 */
class MsgFriendGroupDeleteHandler : AbsPlayerRequestHandler<Player, FriendGroupDeleteReq>() {
    private val friendService: FriendService
        get() = SingletonFactory.getInst(FriendService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: FriendGroupDeleteReq) {
        friendService.handleFriendGroupDelete(owner, request)
    }
}
