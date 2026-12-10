package chat.game.modules.room.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.player.model.Player
import chat.game.modules.room.RoomService
import chat.proto.RoomSetRoleReq

/*
 功能：接收群主设置或取消群管理员的请求。
 */
class MsgRoomSetRoleHandler : AbsPlayerRequestHandler<Player, RoomSetRoleReq>() {
    private val roomService: RoomService
        get() = SingletonFactory.getInst(RoomService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: RoomSetRoleReq) {
        roomService.handleRoomSetRole(owner, request)
    }
}
