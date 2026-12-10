package chat.common.netty

import io.github.oshai.kotlinlogging.KotlinLogging
import io.netty.buffer.ByteBuf
import io.netty.buffer.Unpooled
import io.netty.channel.ChannelHandlerContext
import io.netty.handler.codec.MessageToMessageCodec
import java.security.KeyFactory
import java.security.SecureRandom
import java.security.interfaces.RSAPublicKey
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

private val logger = KotlinLogging.logger {}

/**
 * 混合加密编解码器（严格字节级对齐 SimpleKtActor CryptServerCodec）：
 * 1. 覆写 channelActive 抑制向下游传播，直至完成 RSA/AES 密钥交换后再触发 fireChannelActive()；
 * 2. 首包接收客户端 X.509 DER 编码 RSA 公钥 -> 生成 128 位 AES 密钥 -> 用 RSA/ECB/PKCS1Padding 加密回写客户端；
 * 3. 握手完成后所有上下行帧均使用 AES/ECB/PKCS5Padding 加解密。
 */
class CryptServerCodec : MessageToMessageCodec<ByteBuf, ByteBuf>() {
    private var aesKey: SecretKey? = null
    private val aesEncryptor: Cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
    private val aesDecryptor: Cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")

    override fun channelActive(ctx: ChannelHandlerContext) {
        // 握手完成前抑制 channelActive，避免尚未完成密钥交换就注册业务会话
    }

    override fun decode(ctx: ChannelHandlerContext, msg: ByteBuf, out: MutableList<Any>) {
        // 1. 读取入站帧全部字节，空帧直接忽略
        val bytes = ByteArray(msg.readableBytes())
        msg.readBytes(bytes)
        if (bytes.isEmpty()) {
            return
        }

        // 2. 尚未完成密钥交换时，将首包交由 RSA/AES 握手流程处理
        if (aesKey == null) {
            handleHandshake(ctx, bytes)
            return
        }

        // 3. 握手完成后使用会话 AES 密钥解密并向下游投递明文
        val decrypted = aesDecryptor.doFinal(bytes)
        out.add(Unpooled.wrappedBuffer(decrypted))
    }

    override fun encode(ctx: ChannelHandlerContext, msg: ByteBuf, out: MutableList<Any>) {
        // 1. 校验会话 AES 密钥已就绪，未初始化则丢弃下行帧
        val key = aesKey
        if (key == null) {
            logger.error { "AES 密钥尚未初始化，丢弃下行帧: channel=${ctx.channel().id().asShortText()}" }
            return
        }
        // 2. 读取明文字节并执行 AES 加密后输出密文帧
        val plain = ByteArray(msg.readableBytes())
        msg.readBytes(plain)
        val encrypted = aesEncryptor.doFinal(plain)
        out.add(Unpooled.wrappedBuffer(encrypted))
    }

    private fun handleHandshake(ctx: ChannelHandlerContext, rsaPubKeyBytes: ByteArray) {
        try {
            // 1. 随机生成 128 位会话 AES 密钥并初始化加解密 Cipher
            val keyGenerator = KeyGenerator.getInstance("AES")
            val secureRandom = SecureRandom.getInstance("SHA1PRNG")
            keyGenerator.init(128, secureRandom)
            val generated = keyGenerator.generateKey()
            val rawAesKey = generated.encoded
            val secretKey = SecretKeySpec(rawAesKey, "AES")

            aesDecryptor.init(Cipher.DECRYPT_MODE, secretKey)
            aesEncryptor.init(Cipher.ENCRYPT_MODE, secretKey)

            // 2. 解析客户端上传的 X.509 RSA 公钥并加密会话 AES 密钥
            val keyFactory = KeyFactory.getInstance("RSA")
            val rsaPublicKey = keyFactory.generatePublic(X509EncodedKeySpec(rsaPubKeyBytes)) as RSAPublicKey
            val rsaCipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
            rsaCipher.init(Cipher.ENCRYPT_MODE, rsaPublicKey)
            val encryptedAesKey = rsaCipher.doFinal(rawAesKey)

            // 3. 保存密钥、回写加密后的 AES 密钥并向下游补发 channelActive
            aesKey = secretKey
            ctx.writeAndFlush(Unpooled.wrappedBuffer(encryptedAesKey))
            ctx.fireChannelActive()
            logger.debug { "RSA/AES 密钥交换完成: channel=${ctx.channel().id().asShortText()}" }
        } catch (ex: Exception) {
            // 4. 握手任意环节失败时记录告警并立即关闭连接
            logger.warn(ex) { "RSA/AES 握手失败，关闭连接: channel=${ctx.channel().id().asShortText()}" }
            ctx.close()
        }
    }
}
