package chat.center

import chat.center.modules.center.model.CenterActorId
import chat.center.modules.center.rpc.CenterRpcServiceImpl
import chat.common.CommonStart
import chat.common.actor.ActorManagerService
import chat.common.config.NodeKind
import chat.common.config.NodeLaunchArgs
import chat.common.constant.ChatConstants
import chat.common.constant.PackageConstant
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
    // 已感知在线的 Game 节点进程名集合（例如 game1、game2）
    private val knownGameProcessNameSet: MutableSet<String> = ConcurrentHashMap.newKeySet()
    // 已感知在线的 Chat 房间服节点 ID 集合
    private val knownChatNodeIdSet: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    override suspend fun start(launchArgs: NodeLaunchArgs) {
        // 1. 启动公共基础设施并获取 Actor 与 gRPC 核心服务实例
        val nodeInfo = CommonStart.start(launchArgs, PackageConstant.CENTER_SERVICES)
        val runtimeNodeConfig = CommonStart.runtimeNodeConfig
        val actorManagerService = SingletonFactory.getInst(ActorManagerService::class.java)
        val centerRpcServiceImpl = SingletonFactory.getInst(CenterRpcServiceImpl::class.java)

        // 2. 订阅 Game 节点变化，节点掉线时通知 CenterActor 清理该节点在线玩家
        knownGameProcessNameSet.clear()
        knownGameProcessNameSet.addAll(NacosServiceDiscovery.getNodes(NodeKind.game).values.map { it.processName })
        NacosServiceDiscovery.subscribe(NodeKind.game) {
            val currentGameProcessNameSet = NacosServiceDiscovery.getNodes(NodeKind.game).values.map { it.processName }.toSet()
            val offlineGameProcessNameList = knownGameProcessNameSet.filter { it !in currentGameProcessNameSet }
            knownGameProcessNameSet.clear()
            knownGameProcessNameSet.addAll(currentGameProcessNameSet)
            for (offlineGameProcessName in offlineGameProcessNameList) {
                actorManagerService.postProto(
                    CenterActorId,
                    CenterGameOfflineAsk.newBuilder().setGameId(offlineGameProcessName).build(),
                )
            }
        }

        // 3. 订阅 Chat 节点变化，节点掉线时通知 CenterActor 清空关联群聊在线缓存
        knownChatNodeIdSet.clear()
        knownChatNodeIdSet.addAll(NacosServiceDiscovery.getNodes(NodeKind.chat).keys.map { it.id })
        NacosServiceDiscovery.subscribe(NodeKind.chat) {
            val currentChatNodeIdSet = NacosServiceDiscovery.getNodes(NodeKind.chat).keys.map { it.id }.toSet()
            val offlineChatNodeIdList = knownChatNodeIdSet.filter { it !in currentChatNodeIdSet }
            knownChatNodeIdSet.clear()
            knownChatNodeIdSet.addAll(currentChatNodeIdSet)
            for (offlineChatNodeId in offlineChatNodeIdList) {
                actorManagerService.postProto(
                    CenterActorId,
                    CenterChatNodeOfflineAsk.newBuilder().setChatNodeId(offlineChatNodeId).build(),
                )
            }
        }

        // 4. 启动 Center gRPC 服务并监听配置端口
        val server = NettyServerBuilder.forPort(runtimeNodeConfig.grpcPort)
            .addService(centerRpcServiceImpl)
            .keepAliveTime(ChatConstants.GRPC_KEEP_ALIVE_TIME_SEC, TimeUnit.SECONDS)
            .keepAliveTimeout(ChatConstants.GRPC_KEEP_ALIVE_TIMEOUT_SEC, TimeUnit.SECONDS)
            .permitKeepAliveWithoutCalls(true)
            .build()
            .start()
        grpcServer = server

        // 5. 将当前 Center 节点注册到 Nacos 对外提供服务
        NacosClient.registerCurrentNode(nodeInfo)
        logger.info {
            "Center 全局节点启动完成: process=${nodeInfo.processName}, grpcPort=${runtimeNodeConfig.grpcPort}, privateIp=${runtimeNodeConfig.privateIp}"
        }
    }

    override suspend fun stop() {
        // 1. 从 Nacos 注销当前 Center 节点，避免新流量继续路由
        NacosClient.deregisterCurrentNode()

        // 2. 优雅关闭 Center gRPC 服务，超时后强制停止
        val server = grpcServer
        if (server != null) {
            server.shutdown()
            if (!server.awaitTermination(ChatConstants.GRPC_SHUTDOWN_TIMEOUT_SEC, TimeUnit.SECONDS)) {
                server.shutdownNow()
            }
        }
        grpcServer = null

        // 3. 停止公共基础设施（Actor、MongoDB、Nacos 客户端等）
        CommonStart.stop()
        logger.info { "Center 全局节点已停止" }
    }
}
