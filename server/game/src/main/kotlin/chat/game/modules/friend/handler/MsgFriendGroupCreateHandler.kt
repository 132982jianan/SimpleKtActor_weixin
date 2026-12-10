package chat.game.modules.friend.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.friend.FriendService
import chat.game.modules.player.model.Player
import chat.proto.FriendGroupCreateReq

/*
 功能：接收创建好友分组的请求。
 */
class MsgFriendGroupCreateHandler : AbsPlayerRequestHandler<Player, FriendGroupCreateReq>() {
    private val friendService: FriendService
        get() = SingletonFactory.getInst(FriendService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: FriendGroupCreateReq) {
        friendService.handleFriendGroupCreate(owner, request)
    }
}
