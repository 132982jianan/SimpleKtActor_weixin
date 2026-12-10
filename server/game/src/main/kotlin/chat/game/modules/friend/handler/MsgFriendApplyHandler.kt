package chat.game.modules.friend.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.friend.FriendService
import chat.game.modules.player.model.Player
import chat.proto.FriendApplyReq

/*
 功能：接收发起添加好友申请的请求。
 */
class MsgFriendApplyHandler : AbsPlayerRequestHandler<Player, FriendApplyReq>() {
    private val friendService: FriendService
        get() = SingletonFactory.getInst(FriendService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: FriendApplyReq) {
        friendService.handleFriendApply(owner, request)
    }
}
