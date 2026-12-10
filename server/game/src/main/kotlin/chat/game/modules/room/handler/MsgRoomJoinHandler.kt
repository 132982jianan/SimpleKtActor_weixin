package chat.game.modules.room.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.player.model.Player
import chat.game.modules.room.RoomService
import chat.proto.RoomJoinReq

/*
 功能：接收加入指定聊天房间的请求。
 */
class MsgRoomJoinHandler : AbsPlayerRequestHandler<Player, RoomJoinReq>() {
    private val roomService: RoomService
        get() = SingletonFactory.getInst(RoomService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: RoomJoinReq) {
        roomService.handleRoomJoin(owner, request)
    }
}
