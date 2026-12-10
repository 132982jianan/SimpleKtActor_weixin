package chat.portal.modules.game.model

import kotlinx.serialization.Serializable

/*
 功能：Portal GET /game 返回的可连接 Game 节点公网地址（集群未就绪时字段为空）。
 */
@Serializable
data class GameAddressResponse(
    // 分配的 Game 节点对外 IP
    val ip: String? = null,
    // 分配的 Game 节点 WebSocket 端口
    val port: Int? = null,
    // 分配的 Game 节点编号
    val nodeId: Int? = null,
    // 分配的 Game 节点进程名（如 game1）
    val processName: String? = null,
    // 客户端直连的 WebSocket 完整 URL
    val wsUrl: String? = null,
)
