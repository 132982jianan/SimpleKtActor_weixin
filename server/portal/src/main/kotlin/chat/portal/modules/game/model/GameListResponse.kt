package chat.portal.modules.game.model

import kotlinx.serialization.Serializable

@Serializable
data class GameListResponse(
    val ready: Boolean,
    val chatCount: Int,
    val games: List<GameNodeItem>,
)
