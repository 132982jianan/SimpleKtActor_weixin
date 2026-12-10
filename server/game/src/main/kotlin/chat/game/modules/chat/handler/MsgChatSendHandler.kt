package chat.game.modules.chat.handler

import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.game.modules.chat.ChatService
import chat.game.modules.player.model.Player
import chat.proto.ChatSendReq

/*
 功能：接收发送群聊或私聊消息的请求。
 */
class MsgChatSendHandler : AbsPlayerRequestHandler<Player, ChatSendReq>() {
    private val chatService: ChatService
        get() = SingletonFactory.getInst(ChatService::class.java)

    override suspend fun handlePlayerRequest(owner: Player, request: ChatSendReq) {
        chatService.handleChatSend(owner, request)
    }
}
