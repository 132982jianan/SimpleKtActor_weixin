package chat.game.modules.friend.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.friend.FriendService
import chat.game.modules.player.model.Player
import chat.proto.FriendDataReq

/*
 功能：接收查询好友列表、分组与待处理申请的请求。
 */
class MsgFriendDataHandler : AbsPlayerRequestHandler<Player, FriendDataReq>() {
    private val friendService: FriendService
        get() = SingletonFactory.getInst(FriendService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: FriendDataReq) {
        friendService.handleFriendData(owner, request)
    }
}
