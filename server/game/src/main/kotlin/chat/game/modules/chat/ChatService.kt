package chat.game.modules.chat

import chat.common.rpc.Cluster
import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.game.modules.player.PlayerService
import chat.game.modules.player.model.Player
import chat.game.modules.session.SessionService
import chat.proto.ChatHistoryReq
import chat.proto.ChatHistoryResp
import chat.proto.ChatSendReq
import chat.proto.ChatSendResp
import chat.proto.ErrorCode
import chat.proto.MsgId
import chat.rpc.proto.CenterChatHistoryAsk
import chat.rpc.proto.CenterChatSendAsk

/**
 * Game 聊天领域服务对外唯一入口（对齐 SimpleKtActor ChatService）。
 */
object ChatService : IService {
    private val playerService: PlayerService
        get() = SingletonFactory.getInst(PlayerService::class.java)

    private val sessionService: SessionService
        get() = SingletonFactory.getInst(SessionService::class.java)

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发发送群聊或一对一私聊请求并回包给客户端。
     */
    suspend fun handleChatSend(player: Player, request: ChatSendReq) {
        val answer = Cluster.callCenter { stub ->
            stub.chatSend(
                CenterChatSendAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: ChatSendResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgChatSendResp, resp)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发拉取群聊或私聊历史记录请求并回包给客户端。
     */
    suspend fun handleChatHistory(player: Player, request: ChatHistoryReq) {
        val answer = Cluster.callCenter { stub ->
            stub.chatHistory(
                CenterChatHistoryAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: ChatHistoryResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgChatHistoryResp, resp)
    }
}
