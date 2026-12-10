package chat.game.modules.friend.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.friend.FriendService
import chat.game.modules.player.model.Player
import chat.proto.MomentPublishReq

/*
 功能：接收发布纯文字朋友圈的请求。
 */
class MsgMomentPublishHandler : AbsPlayerRequestHandler<Player, MomentPublishReq>() {
    private val friendService: FriendService
        get() = SingletonFactory.getInst(FriendService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: MomentPublishReq) {
        friendService.handleMomentPublish(owner, request)
    }
}
