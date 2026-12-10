package chat.portal.modules.game.model

import kotlinx.serialization.Serializable

/**
 * Portal 分配的可连接 Game 节点公网地址。集群未就绪时省略连接字段。
 */
@Serializable
data class GameAddressResponse(
    val ip: String? = null,
    val port: Int? = null,
    val nodeId: Int? = null,
    val processName: String? = null,
    val wsUrl: String? = null,
)
