package chat.center

import chat.center.modules.center.model.CenterActorId
import chat.center.modules.center.rpc.CenterRpcServiceImpl
import chat.common.CommonStart
import chat.common.actor.ActorManagerService
import chat.common.config.NodeKind
import chat.common.config.RuntimeNodeConfig
import chat.common.lifecycle.IServerStart
import chat.common.nacos.NacosClient
import chat.common.nacos.NacosServiceDiscovery
import chat.common.service.SingletonFactory
import chat.rpc.proto.CenterChatNodeOfflineAsk
import chat.rpc.proto.CenterGameOfflineAsk
import io.github.oshai.kotlinlogging.KotlinLogging
import io.grpc.Server
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private val logger = KotlinLogging.logger {}

/**
 * Center 全局唯一节点启动类：
 * 订阅 Nacos 中 Game 与 Chat 节点变化，启动 CenterRpcService gRPC Server 并注册自身。
 */
object CenterStart : IServerStart {
    private var grpcServer: Server? = null
    private val knownGames: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val knownChatIds: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    override suspend fun start(config: RuntimeNodeConfig) {
        val nodeInfo = CommonStart.start(config, "chat.center")
        val actorManager = SingletonFactory.getInst(ActorManagerService::class.java)
        val rpcService = SingletonFactory.getInst(CenterRpcServiceImpl::class.java)

        knownGames.clear()
        knownGames.addAll(NacosServiceDiscovery.getNodes(NodeKind.game).values.map { it.processName })
        NacosServiceDiscovery.subscribe(NodeKind.game) {
            val currentGames = NacosServiceDiscovery.getNodes(NodeKind.game).values.map { it.processName }.toSet()
            val removed = knownGames.filter { it !in currentGames }
            knownGames.clear()
            knownGames.addAll(currentGames)
            for (offlineGameId in removed) {
                actorManager.postProto(
                    CenterActorId,
                    CenterGameOfflineAsk.newBuilder().setGameId(offlineGameId).build(),
                )
            }
        }

        knownChatIds.clear()
        knownChatIds.addAll(NacosServiceDiscovery.getNodes(NodeKind.chat).keys.map { it.id })
        NacosServiceDiscovery.subscribe(NodeKind.chat) {
            val currentChats = NacosServiceDiscovery.getNodes(NodeKind.chat).keys.map { it.id }.toSet()
            val removed = knownChatIds.filter { it !in currentChats }
            knownChatIds.clear()
            knownChatIds.addAll(currentChats)
            for (offlineChatId in removed) {
                actorManager.postProto(
                    CenterActorId,
                    CenterChatNodeOfflineAsk.newBuilder().setChatNodeId(offlineChatId).build(),
                )
            }
        }

        val server = NettyServerBuilder.forPort(config.grpcPort)
            .addService(rpcService)
            .keepAliveTime(30, TimeUnit.SECONDS)
            .keepAliveTimeout(10, TimeUnit.SECONDS)
            .permitKeepAliveWithoutCalls(true)
            .build()
            .start()
        grpcServer = server

        NacosClient.registerCurrentNode(nodeInfo)
        logger.info {
            "Center 全局节点启动完成: process=${nodeInfo.processName}, grpcPort=${config.grpcPort}, privateIp=${config.privateIp}"
        }
    }

    override suspend fun stop() {
        NacosClient.deregisterCurrentNode()
        grpcServer?.let { server ->
            server.shutdown()
            if (!server.awaitTermination(5, TimeUnit.SECONDS)) {
                server.shutdownNow()
            }
        }
        grpcServer = null
        CommonStart.stop()
        logger.info { "Center 全局节点已停止" }
    }
}
