package chat.center.modules.center.model

/*
 功能：Center 全局会话索引复合键（由 Game 节点标识与会话 ID 组成）。
 */
data class SessionKey(
    // 接入的 Game 节点标识
    val gameId: String,
    // 该 Game 节点内的 SessionActor 会话 ID
    val sessionId: Long,
)
