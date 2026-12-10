package chat.game.clientMessage.registry

import chat.common.proto.ClientMsgProtocol
import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.game.clientMessage.handler.AbsPlayerRequestHandler
import chat.proto.MsgId
import kotlin.reflect.KType
import kotlin.reflect.typeOf

/**
 * 客户端请求协议注册中心（移植自 SimpleKtActor PlayerRequestRegistry）：
 * 自动收集所有 AbsPlayerRequestHandler，并在启动时校验每个客户端请求 MsgId 都有唯一处理器。
 */
class PlayerRequestRegistry : IService {
    private var msgId2HandlerMap = emptyMap<MsgId, AbsPlayerRequestHandler<*, *>>()

    override fun onInit() {
        val registered = mutableMapOf<MsgId, AbsPlayerRequestHandler<*, *>>()
        for (handler in SingletonFactory.getInstances(AbsPlayerRequestHandler::class.java)) {
            val previous = registered.put(handler.msgId, handler)
            require(previous == null) {
                "重复的客户端协议处理器 ${handler.msgId}：${previous?.javaClass?.name} 与 ${handler.javaClass.name}"
            }
        }
        val missing = MsgId.entries.filter(ClientMsgProtocol::isRequest) - registered.keys
        require(missing.isEmpty()) { "以下客户端请求缺少 Game Handler：$missing" }
        msgId2HandlerMap = registered.toMap()
    }

    inline fun <reified Owner : Any> find(id: MsgId): AbsPlayerRequestHandler<Owner, *>? =
        find(id, typeOf<Owner>())

    @PublishedApi
    @Suppress("UNCHECKED_CAST")
    internal fun <Owner : Any> find(id: MsgId, ownerType: KType): AbsPlayerRequestHandler<Owner, *>? =
        msgId2HandlerMap[id]?.takeIf { it.ownerType == ownerType } as? AbsPlayerRequestHandler<Owner, *>
}
