package chat.common.netty

import chat.common.modules.config.ConfigService
import chat.common.modules.config.module.GlobalConfigModule
import io.netty.buffer.ByteBuf
import io.netty.buffer.Unpooled
import io.netty.channel.ChannelHandlerContext
import io.netty.channel.ChannelInboundHandlerAdapter
import io.netty.channel.embedded.EmbeddedChannel
import io.netty.handler.codec.protobuf.ProtobufVarint32FrameDecoder
import io.netty.handler.codec.protobuf.ProtobufVarint32LengthFieldPrepender
import java.security.KeyPairGenerator
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CryptServerCodecTest {

    @Test
    fun `RSA handshake and AES bidirectional encryption roundtrip`() {
        var activeFired = false
        val probe = object : ChannelInboundHandlerAdapter() {
            override fun channelActive(ctx: ChannelHandlerContext) {
                activeFired = true
                super.channelActive(ctx)
            }
        }

        val channel = EmbeddedChannel(
            ProtobufVarint32FrameDecoder(),
            ProtobufVarint32LengthFieldPrepender(),
            CryptServerCodec(),
            probe,
        )

        // 握手完成前抑制向下游传播 channelActive
        assertFalse(activeFired)

        val keyPairGen = KeyPairGenerator.getInstance("RSA")
        keyPairGen.initialize(1024)
        val keyPair = keyPairGen.generateKeyPair()
        val pubDer = keyPair.public.encoded

        // 发送带 varint32 长度前缀的 X.509 DER 公钥
        channel.writeInbound(withVarint32Prefix(pubDer))
        assertTrue(activeFired)

        // 读取服务端返回的 RSA 加密 AES-128 密钥
        val handshakeOut = channel.readOutbound<ByteBuf>()
        val encryptedAesKey = stripVarint32Prefix(handshakeOut)
        handshakeOut.release()

        val rsaDecrypt = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        rsaDecrypt.init(Cipher.DECRYPT_MODE, keyPair.private)
        val rawAesKey = rsaDecrypt.doFinal(encryptedAesKey)
        assertEquals(16, rawAesKey.size)

        val secretKey = SecretKeySpec(rawAesKey, "AES")
        val clientEnc = Cipher.getInstance("AES/ECB/PKCS5Padding")
        clientEnc.init(Cipher.ENCRYPT_MODE, secretKey)
        val clientDec = Cipher.getInstance("AES/ECB/PKCS5Padding")
        clientDec.init(Cipher.DECRYPT_MODE, secretKey)

        // 上行解密校验
        val plainUp = "Hello Chatroom 分布式加密测试".toByteArray(Charsets.UTF_8)
        channel.writeInbound(withVarint32Prefix(clientEnc.doFinal(plainUp)))
        val decodedUpBuf = channel.readInbound<ByteBuf>()
        val decodedUp = ByteArray(decodedUpBuf.readableBytes())
        decodedUpBuf.readBytes(decodedUp)
        decodedUpBuf.release()
        assertContentEquals(plainUp, decodedUp)

        // 下行加密校验
        val plainDown = "Server Push 响应消息".toByteArray(Charsets.UTF_8)
        channel.writeOutbound(Unpooled.wrappedBuffer(plainDown))
        val encodedDownBuf = channel.readOutbound<ByteBuf>()
        val encryptedDown = stripVarint32Prefix(encodedDownBuf)
        encodedDownBuf.release()
        assertContentEquals(plainDown, clientDec.doFinal(encryptedDown))

        channel.finishAndReleaseAll()
    }

    @Test
    fun `Luban GlobalConfig loads exported json values`() {
        ConfigService.ensureLoaded()
        val cfg = GlobalConfigModule.global
        assertEquals(1L, cfg.lobbyRoomId)
        assertEquals("公共大厅", cfg.lobbyRoomName)
        assertEquals(200, cfg.maxHistorySize)
        assertEquals(24, cfg.maxUsernameLen)
        assertEquals(32, cfg.maxRoomNameLen)
        assertEquals(500, cfg.maxMessageLen)
    }

    private fun withVarint32Prefix(body: ByteArray): ByteBuf {
        val buf = Unpooled.buffer(body.size + 5)
        var value = body.size
        while (true) {
            if ((value and 0x7F.inv()) == 0) {
                buf.writeByte(value)
                break
            }
            buf.writeByte((value and 0x7F) or 0x80)
            value = value ushr 7
        }
        buf.writeBytes(body)
        return buf
    }

    private fun stripVarint32Prefix(buf: ByteBuf): ByteArray {
        var len = 0
        var shift = 0
        while (true) {
            val b = buf.readByte().toInt()
            len = len or ((b and 0x7F) shl shift)
            if ((b and 0x80) == 0) {
                break
            }
            shift += 7
        }
        val out = ByteArray(len)
        buf.readBytes(out)
        return out
    }
}
