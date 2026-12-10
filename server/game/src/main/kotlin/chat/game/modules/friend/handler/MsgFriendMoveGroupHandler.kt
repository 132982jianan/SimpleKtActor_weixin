package chat.game.modules.friend.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.friend.FriendService
import chat.game.modules.player.model.Player
import chat.proto.FriendMoveGroupReq

/*
 功能：接收移动好友至指定分组的请求。
 */
class MsgFriendMoveGroupHandler : AbsPlayerRequestHandler<Player, FriendMoveGroupReq>() {
    private val friendService: FriendService
        get() = SingletonFactory.getInst(FriendService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: FriendMoveGroupReq) {
        friendService.handleFriendMoveGroup(owner, request)
    }
}
