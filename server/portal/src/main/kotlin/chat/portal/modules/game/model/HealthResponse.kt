package chat.portal.modules.game.model

import kotlinx.serialization.Serializable

@Serializable
data class HealthResponse(
    val status: String,
    val gameCount: Int,
    val centerCount: Int,
    val chatCount: Int,
    val portalCount: Int,
)
