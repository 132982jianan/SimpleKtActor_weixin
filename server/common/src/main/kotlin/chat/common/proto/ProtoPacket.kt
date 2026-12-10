package chat.common.proto

import chat.proto.ClientMsg
import chat.proto.MsgId
import com.google.protobuf.ByteString
import com.google.protobuf.MessageLite

object ProtoPacket {
    fun buildClientMsg(msgId: MsgId, payload: MessageLite): ClientMsg =
        ClientMsg.newBuilder()
            .setMsgId(msgId)
            .setBody(payload.toByteString())
            .build()

    fun buildClientMsg(msgIdNumber: Int, body: ByteString): ClientMsg =
        ClientMsg.newBuilder()
            .setMsgIdValue(msgIdNumber)
            .setBody(body)
            .build()
}
