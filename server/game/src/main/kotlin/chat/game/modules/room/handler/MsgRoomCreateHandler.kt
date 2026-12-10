package chat.game.modules.room.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.player.model.Player
import chat.game.modules.room.RoomService
import chat.proto.RoomCreateReq

/*
 功能：接收创建自定义聊天房间的请求。
 */
class MsgRoomCreateHandler : AbsPlayerRequestHandler<Player, RoomCreateReq>() {
    private val roomService: RoomService
        get() = SingletonFactory.getInst(RoomService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: RoomCreateReq) {
        roomService.handleRoomCreate(owner, request)
    }
}
