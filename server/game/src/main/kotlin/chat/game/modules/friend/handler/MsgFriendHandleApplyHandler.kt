package chat.game.modules.friend.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.friend.FriendService
import chat.game.modules.player.model.Player
import chat.proto.FriendHandleApplyReq

/*
 功能：接收审批好友申请（同意/拒绝）的请求。
 */
class MsgFriendHandleApplyHandler : AbsPlayerRequestHandler<Player, FriendHandleApplyReq>() {
    private val friendService: FriendService
        get() = SingletonFactory.getInst(FriendService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: FriendHandleApplyReq) {
        friendService.handleFriendHandleApply(owner, request)
    }
}
