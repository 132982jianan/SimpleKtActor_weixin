package chat.game.modules.room.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.player.model.Player
import chat.game.modules.room.RoomService
import chat.proto.RoomKickReq

/*
 功能：接收群主或管理员移出群成员的请求。
 */
class MsgRoomKickHandler : AbsPlayerRequestHandler<Player, RoomKickReq>() {
    private val roomService: RoomService
        get() = SingletonFactory.getInst(RoomService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: RoomKickReq) {
        roomService.handleRoomKick(owner, request)
    }
}
