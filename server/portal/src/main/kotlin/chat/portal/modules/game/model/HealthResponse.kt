package chat.portal.modules.game.model

import kotlinx.serialization.Serializable

/*
 功能：Portal GET /health 返回的全集群健康检查响应。
 */
@Serializable
data class HealthResponse(
    // 集群健康状态（ok=全部就绪 degraded=部分核心节点缺失）
    val status: String,
    // 当前健康的 Game 节点数
    val gameCount: Int,
    // 当前健康的 Center 节点数
    val centerCount: Int,
    // 当前健康的 Chat 节点数
    val chatCount: Int,
    // 当前健康的 Portal 节点数
    val portalCount: Int,
)
