package chat.portal.modules.game.model

import kotlinx.serialization.Serializable

/*
 功能：单个健康 Game 接入节点信息条目。
 */
@Serializable
data class GameNodeItem(
    // Game 节点编号
    val nodeId: Int,
    // Game 节点进程名（如 game1）
    val processName: String,
    // Game 节点对外 IP
    val ip: String,
    // Game 节点 WebSocket 端口
    val port: Int,
    // 客户端直连的 WebSocket 完整 URL
    val wsUrl: String,
)
