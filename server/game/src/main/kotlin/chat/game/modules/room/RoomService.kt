package chat.game.modules.room

import chat.common.rpc.Cluster
import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.game.modules.player.PlayerService
import chat.game.modules.player.model.Player
import chat.game.modules.session.SessionService
import chat.proto.ErrorCode
import chat.proto.MsgId
import chat.proto.RoomCreateReq
import chat.proto.RoomCreateResp
import chat.proto.RoomJoinReq
import chat.proto.RoomJoinResp
import chat.proto.RoomKickReq
import chat.proto.RoomKickResp
import chat.proto.RoomLeaveReq
import chat.proto.RoomLeaveResp
import chat.proto.RoomListReq
import chat.proto.RoomListResp
import chat.proto.RoomMembersReq
import chat.proto.RoomMembersResp
import chat.proto.RoomSetRoleReq
import chat.proto.RoomSetRoleResp
import chat.proto.RoomUpdateNoticeReq
import chat.proto.RoomUpdateNoticeResp
import chat.rpc.proto.CenterRoomCreateAsk
import chat.rpc.proto.CenterRoomJoinAsk
import chat.rpc.proto.CenterRoomKickAsk
import chat.rpc.proto.CenterRoomLeaveAsk
import chat.rpc.proto.CenterRoomListAsk
import chat.rpc.proto.CenterRoomMembersAsk
import chat.rpc.proto.CenterRoomSetRoleAsk
import chat.rpc.proto.CenterRoomUpdateNoticeAsk

/**
 * Game 房间与群管理领域服务对外唯一入口（通过 Cluster 委托 Center 节点处理）。
 */
object RoomService : IService {
    private val playerService: PlayerService
        get() = SingletonFactory.getInst(PlayerService::class.java)

    private val sessionService: SessionService
        get() = SingletonFactory.getInst(SessionService::class.java)

    suspend fun handleRoomList(player: Player, @Suppress("UNUSED_PARAMETER") request: RoomListReq) {
        val answer = Cluster.callCenter { stub ->
            stub.roomList(
                CenterRoomListAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: RoomListResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgRoomListResp, resp)
    }

    suspend fun handleRoomCreate(player: Player, request: RoomCreateReq) {
        val answer = Cluster.callCenter { stub ->
            stub.roomCreate(
                CenterRoomCreateAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: RoomCreateResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgRoomCreateResp, resp)
    }

    suspend fun handleRoomJoin(player: Player, request: RoomJoinReq) {
        val answer = Cluster.callCenter { stub ->
            stub.roomJoin(
                CenterRoomJoinAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: RoomJoinResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgRoomJoinResp, resp)
    }

    suspend fun handleRoomLeave(player: Player, request: RoomLeaveReq) {
        val answer = Cluster.callCenter { stub ->
            stub.roomLeave(
                CenterRoomLeaveAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: RoomLeaveResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgRoomLeaveResp, resp)
    }

    suspend fun handleRoomMembers(player: Player, request: RoomMembersReq) {
        val answer = Cluster.callCenter { stub ->
            stub.roomMembers(
                CenterRoomMembersAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: RoomMembersResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgRoomMembersResp, resp)
    }

    suspend fun handleRoomSetRole(player: Player, request: RoomSetRoleReq) {
        val answer = Cluster.callCenter { stub ->
            stub.roomSetRole(
                CenterRoomSetRoleAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: RoomSetRoleResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgRoomSetRoleResp, resp)
    }

    suspend fun handleRoomKick(player: Player, request: RoomKickReq) {
        val answer = Cluster.callCenter { stub ->
            stub.roomKick(
                CenterRoomKickAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: RoomKickResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgRoomKickResp, resp)
    }

    suspend fun handleRoomUpdateNotice(player: Player, request: RoomUpdateNoticeReq) {
        val answer = Cluster.callCenter { stub ->
            stub.roomUpdateNotice(
                CenterRoomUpdateNoticeAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: RoomUpdateNoticeResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgRoomUpdateNoticeResp, resp)
    }
}
