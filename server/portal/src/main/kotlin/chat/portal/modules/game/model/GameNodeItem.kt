package chat.portal.modules.game.model

import kotlinx.serialization.Serializable

@Serializable
data class GameNodeItem(
    val nodeId: Int,
    val processName: String,
    val ip: String,
    val port: Int,
    val wsUrl: String,
)
