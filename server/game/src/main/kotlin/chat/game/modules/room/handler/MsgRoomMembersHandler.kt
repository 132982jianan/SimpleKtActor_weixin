package chat.game.modules.room.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.player.model.Player
import chat.game.modules.room.RoomService
import chat.proto.RoomMembersReq

/*
 功能：接收查询群成员列表与群公告的请求。
 */
class MsgRoomMembersHandler : AbsPlayerRequestHandler<Player, RoomMembersReq>() {
    private val roomService: RoomService
        get() = SingletonFactory.getInst(RoomService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: RoomMembersReq) {
        roomService.handleRoomMembers(owner, request)
    }
}
