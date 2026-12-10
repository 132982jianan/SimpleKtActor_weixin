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
        // 1. 扫描所有 AbsPlayerRequestHandler 单例并按 MsgId 去重登记
        val discoveredMsgId2HandlerMap = mutableMapOf<MsgId, AbsPlayerRequestHandler<*, *>>()
        for (handler in SingletonFactory.getInstances(AbsPlayerRequestHandler::class.java)) {
            val previous = discoveredMsgId2HandlerMap.put(handler.msgId, handler)
            require(previous == null) {
                "重复的客户端协议处理器 ${handler.msgId}：${previous?.javaClass?.name} 与 ${handler.javaClass.name}"
            }
        }

        // 2. 校验每个客户端请求型 MsgId 均已注册对应处理器，避免遗漏
        val missingRequestMsgIdList = MsgId.entries.filter(ClientMsgProtocol::isRequest) - discoveredMsgId2HandlerMap.keys
        require(missingRequestMsgIdList.isEmpty()) { "以下客户端请求缺少 Game Handler：$missingRequestMsgIdList" }

        // 3. 冻结为不可变映射表供运行时并发查询
        msgId2HandlerMap = discoveredMsgId2HandlerMap.toMap()
    }

    inline fun <reified Owner : Any> find(id: MsgId): AbsPlayerRequestHandler<Owner, *>? {
        return find(id, typeOf<Owner>())
    }

    @PublishedApi
    @Suppress("UNCHECKED_CAST")
    internal fun <Owner : Any> find(id: MsgId, ownerType: KType): AbsPlayerRequestHandler<Owner, *>? {
        val handler = msgId2HandlerMap[id]
        if (handler == null || handler.ownerType != ownerType) {
            return null
        }
        return handler as? AbsPlayerRequestHandler<Owner, *>
    }
}
