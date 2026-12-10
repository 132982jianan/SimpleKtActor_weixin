package chat.common.constant

/*
 功能：全局业务与网络通信基础常量（对齐 SimpleKtActor GameConstants），集中管理避免魔法数字与硬编码字符串分散。
 */
object ChatConstants {
    // 新注册玩家 ID 起始偏移基数
    const val PLAYER_ID_BASE: Long = 10_000L

    // 系统消息发送者玩家 ID
    const val SYSTEM_PLAYER_ID: Long = 0L

    // 系统消息发送者显示名称
    const val SYSTEM_SENDER_NAME: String = "系统"

    // 常驻公共大厅默认群公告文案
    const val DEFAULT_LOBBY_NOTICE: String = "欢迎来到分布式聊天室公共大厅！支持群聊、私聊、好友分组与朋友圈。"

    // 好友申请验证留言最大字符长度
    const val MAX_FRIEND_APPLY_REMARK_LEN: Int = 100

    // 节点间 gRPC KeepAlive 心跳间隔（秒）
    const val GRPC_KEEP_ALIVE_TIME_SEC: Long = 30L

    // 节点间 gRPC KeepAlive 超时时间（秒）
    const val GRPC_KEEP_ALIVE_TIMEOUT_SEC: Long = 10L

    // gRPC Server 停机优雅等待超时（秒）
    const val GRPC_SHUTDOWN_TIMEOUT_SEC: Long = 5L

    // 节点间 gRPC 单条消息最大接收字节数（16 MiB）
    const val GRPC_MAX_INBOUND_MESSAGE_SIZE: Int = 16 * 1024 * 1024
}
