package chat.game.modules.room.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.player.model.Player
import chat.game.modules.room.RoomService
import chat.proto.RoomListReq

/*
 功能：接收获取全部聊天房间列表的请求。
 */
class MsgRoomListHandler : AbsPlayerRequestHandler<Player, RoomListReq>() {
    private val roomService: RoomService
        get() = SingletonFactory.getInst(RoomService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: RoomListReq) {
        roomService.handleRoomList(owner, request)
    }
}
