package chat.portal.modules.game.model

import kotlinx.serialization.Serializable

/*
 功能：Portal GET /games 返回的健康 Game 节点清单响应。
 */
@Serializable
data class GameListResponse(
    // 集群核心节点（center/chat/game）是否全部就绪
    val ready: Boolean,
    // 当前健康的 Chat 分片节点数量
    val chatCount: Int,
    // 当前健康的 Game 接入节点列表
    val games: List<GameNodeItem>,
)
