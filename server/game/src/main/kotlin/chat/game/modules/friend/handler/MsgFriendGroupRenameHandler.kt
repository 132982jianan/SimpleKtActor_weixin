package chat.game.modules.friend.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.friend.FriendService
import chat.game.modules.player.model.Player
import chat.proto.FriendGroupRenameReq

/*
 功能：接收重命名好友分组的请求。
 */
class MsgFriendGroupRenameHandler : AbsPlayerRequestHandler<Player, FriendGroupRenameReq>() {
    private val friendService: FriendService
        get() = SingletonFactory.getInst(FriendService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: FriendGroupRenameReq) {
        friendService.handleFriendGroupRename(owner, request)
    }
}
