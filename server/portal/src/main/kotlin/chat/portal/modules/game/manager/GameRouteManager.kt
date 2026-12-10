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
    /*
     功能：（Client HTTP GET /health -> Portal）统计 Nacos 发现的各类型节点数量并评估集群是否就绪。
     */
    fun getHealthStatus(): HealthResponse {
        // 1. 从 Nacos 服务发现获取各角色当前在线节点集合
        val gameNodes = NacosServiceDiscovery.getNodes(NodeKind.game)
        val centerNodes = NacosServiceDiscovery.getNodes(NodeKind.center)
        val chatNodes = NacosServiceDiscovery.getNodes(NodeKind.chat)
        val portalNodes = NacosServiceDiscovery.getNodes(NodeKind.portal)

        // 2. 校验 Center、Chat 与 Game 均存在在线节点，评估集群健康状态
        val ready = centerNodes.isNotEmpty() && chatNodes.isNotEmpty() && gameNodes.isNotEmpty()
        val status = if (ready) {
            "ok"
        } else {
            "degraded"
        }

        // 3. 汇总各角色在线实例数返回健康概览
        return HealthResponse(
            status = status,
            gameCount = gameNodes.size,
            centerCount = centerNodes.size,
            chatCount = chatNodes.size,
            portalCount = portalNodes.size,
        )
    }

    /*
     功能：（Client HTTP GET /game -> Portal）校验 Center/Chat 均在线后轮询分配一个健康的 Game 接入地址。
     */
    fun selectGameAddress(): GameAddressResponse {
        // 1. 校验核心依赖节点（Center 与 Chat）均在线，缺失时返回空地址拒绝分配
        val centerNodes = NacosServiceDiscovery.getNodes(NodeKind.center)
        val chatNodes = NacosServiceDiscovery.getNodes(NodeKind.chat)
        if (centerNodes.isEmpty() || chatNodes.isEmpty()) {
            return GameAddressResponse()
        }

        // 2. 通过轮询策略选出一个健康 Game 接入节点
        val selected = NacosServiceDiscovery.chooseRoundRobin(NodeKind.game)
        if (selected == null) {
            return GameAddressResponse()
        }

        // 3. 组装客户端 WebSocket 连接地址并返回分配结果
        val wsUrl = buildWsUrl(selected.publicIp, selected.publicWsPort)
        return GameAddressResponse(
            ip = selected.publicIp,
            port = selected.publicWsPort,
            nodeId = selected.nodeId.id,
            processName = selected.processName,
            wsUrl = wsUrl,
        )
    }

    /*
     功能：（Client HTTP GET /games -> Portal）按 nodeId 升序返回全部可用 Game 接入节点清单。
     */
    fun listGames(): GameListResponse {
        // 1. 查询核心服务在线情况与按 nodeId 升序排列的全部健康 Game 节点
        val centerNodeId2InfoMap = NacosServiceDiscovery.getNodes(NodeKind.center)
        val chatNodeId2InfoMap = NacosServiceDiscovery.getNodes(NodeKind.chat)
        val healthyGameNodeList = NacosServiceDiscovery.getNodes(NodeKind.game).values.sortedBy { it.nodeId.id }

        // 2. 为每个 Game 节点组装对外 WebSocket 接入信息
        val gameNodeItemList = healthyGameNodeList.map { gameNode ->
            GameNodeItem(
                nodeId = gameNode.nodeId.id,
                processName = gameNode.processName,
                ip = gameNode.publicIp,
                port = gameNode.publicWsPort,
                wsUrl = buildWsUrl(gameNode.publicIp, gameNode.publicWsPort),
            )
        }

        // 3. 结合集群就绪标识与 Chat 节点数量返回完整列表
        return GameListResponse(
            ready = centerNodeId2InfoMap.isNotEmpty() && chatNodeId2InfoMap.isNotEmpty() && gameNodeItemList.isNotEmpty(),
            chatCount = chatNodeId2InfoMap.size,
            games = gameNodeItemList,
        )
    }

    /*
     功能：根据对外 IP 与端口组装客户端 WebSocket 连接 URL（兼容 IPv6 地址格式）。
     */
    private fun buildWsUrl(ip: String, port: Int): String {
        val host = if (ip.contains(':') && !ip.startsWith('[')) {
            "[$ip]"
        } else {
            ip
        }
        return "ws://$host:$port/ws"
    }
}
