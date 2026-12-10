package chat.common.proto

import chat.proto.MsgId

/**
 * 客户端协议号判断工具（Req 为奇数，Resp / Push 为偶数，对齐 SimpleKtActor ClientMsgProtocol）。
 */
object ClientMsgProtocol {
    fun isRequest(msgId: MsgId): Boolean {
        return msgId != MsgId.MsgNone && msgId != MsgId.UNRECOGNIZED && msgId.number > 0 && msgId.number % 2 == 1
    }
}
