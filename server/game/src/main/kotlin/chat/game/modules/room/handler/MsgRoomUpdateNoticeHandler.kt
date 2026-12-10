package chat.game.modules.room.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.player.model.Player
import chat.game.modules.room.RoomService
import chat.proto.RoomUpdateNoticeReq

/*
 功能：接收群主或管理员更新群公告的请求。
 */
class MsgRoomUpdateNoticeHandler : AbsPlayerRequestHandler<Player, RoomUpdateNoticeReq>() {
    private val roomService: RoomService
        get() = SingletonFactory.getInst(RoomService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: RoomUpdateNoticeReq) {
        roomService.handleRoomUpdateNotice(owner, request)
    }
}
