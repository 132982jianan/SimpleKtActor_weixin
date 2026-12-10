package chat.game.modules.chat.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.chat.ChatService
import chat.game.modules.player.model.Player
import chat.proto.ChatHistoryReq

/*
 功能：接收拉取房间或私聊历史记录的请求。
 */
class MsgChatHistoryHandler : AbsPlayerRequestHandler<Player, ChatHistoryReq>() {
    private val chatService: ChatService
        get() = SingletonFactory.getInst(ChatService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: ChatHistoryReq) {
        chatService.handleChatHistory(owner, request)
    }
}
