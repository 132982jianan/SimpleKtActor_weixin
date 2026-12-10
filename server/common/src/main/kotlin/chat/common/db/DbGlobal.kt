package chat.common.db

import chat.common.mongo.DbDocument
import kotlinx.serialization.Serializable

/*
 功能：全局原子序列号持久化文档（集合名：Global，对齐 SimpleKtActor DbGlobal），使用强类型 SeqType 枚举替代硬编码字符串键。
 */
@Serializable
data class DbGlobal(
    // 全局唯一文档主键（固定为 ID = 1）
    override val _id: Int = ID,
    // 各类业务自增序列号映射（SeqType -> 当前最新序号）
    val seq: Map<SeqType, Long> = emptyMap(),
) : DbDocument<Int> {
    companion object {
        // 全局单文档主键常量
        const val ID: Int = 1
    }

    /*
     功能：全局自增序列号业务域枚举，禁止在业务代码中手写计数器字符串。
     */
    enum class SeqType {
        // 玩家 ID 序列
        Player,
        // 群聊房间 ID 序列
        Room,
        // 聊天消息 ID 序列（群聊与私聊共用全局唯一）
        Message,
        // 朋友圈动态 ID 序列
        Moment,
    }
}
