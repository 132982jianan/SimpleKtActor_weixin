package chat.portal.modules.game.manager

import chat.common.config.NodeKind
import chat.common.nacos.NacosServiceDiscovery
import chat.common.service.IService
import chat.portal.modules.game.model.GameAddressResponse
import chat.portal.modules.game.model.GameListResponse
import chat.portal.modules.game.model.GameNodeItem
import chat.portal.modules.game.model.HealthResponse

/**
 * Portal Game 节点路由与集群健康状态管理器（校验 center + chat + game 全部就绪）。
 */
object GameRouteManager : IService {
    fun getHealthStatus(): HealthResponse {
        val gameNodes = NacosServiceDiscovery.getNodes(NodeKind.game)
        val centerNodes = NacosServiceDiscovery.getNodes(NodeKind.center)
        val chatNodes = NacosServiceDiscovery.getNodes(NodeKind.chat)
        val portalNodes = NacosServiceDiscovery.getNodes(NodeKind.portal)
        val ready = centerNodes.isNotEmpty() && chatNodes.isNotEmpty() && gameNodes.isNotEmpty()
        return HealthResponse(
            status = if (ready) "ok" else "degraded",
            gameCount = gameNodes.size,
            centerCount = centerNodes.size,
            chatCount = chatNodes.size,
            portalCount = portalNodes.size,
        )
    }

    fun selectGameAddress(): GameAddressResponse {
        val centerNodes = NacosServiceDiscovery.getNodes(NodeKind.center)
        val chatNodes = NacosServiceDiscovery.getNodes(NodeKind.chat)
        if (centerNodes.isEmpty() || chatNodes.isEmpty()) {
            return GameAddressResponse()
        }
        val selected = NacosServiceDiscovery.chooseRoundRobin(NodeKind.game) ?: return GameAddressResponse()
        val wsUrl = buildWsUrl(selected.publicIp, selected.publicWsPort)
        return GameAddressResponse(
            ip = selected.publicIp,
            port = selected.publicWsPort,
            nodeId = selected.nodeId.id,
            processName = selected.processName,
            wsUrl = wsUrl,
        )
    }

    fun listGames(): GameListResponse {
        val centerNodes = NacosServiceDiscovery.getNodes(NodeKind.center)
        val chatNodes = NacosServiceDiscovery.getNodes(NodeKind.chat)
        val gameNodes = NacosServiceDiscovery.getNodes(NodeKind.game).values.sortedBy { it.nodeId.id }
        val items = gameNodes.map { node ->
            GameNodeItem(
                nodeId = node.nodeId.id,
                processName = node.processName,
                ip = node.publicIp,
                port = node.publicWsPort,
                wsUrl = buildWsUrl(node.publicIp, node.publicWsPort),
            )
        }
        return GameListResponse(
            ready = centerNodes.isNotEmpty() && chatNodes.isNotEmpty() && items.isNotEmpty(),
            chatCount = chatNodes.size,
            games = items,
        )
    }

    private fun buildWsUrl(ip: String, port: Int): String {
        val host = if (ip.contains(':') && !ip.startsWith('[')) "[$ip]" else ip
        return "ws://$host:$port/ws"
    }
}
