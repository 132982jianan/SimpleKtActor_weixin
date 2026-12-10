package chat.common

import chat.common.config.NodeKind
import chat.common.config.RuntimeNodeConfig
import chat.common.mongo.Db
import chat.common.mongo.Mongo
import chat.common.nacos.NacosClient
import chat.common.nacos.NacosServiceDiscovery
import chat.common.nacos.NodeInfo
import chat.common.rpc.RpcClient
import chat.common.service.ServiceLifecycle
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * 全节点公共启动与停机基座（对齐 SimpleKtActor CommonStart）：
 * 统一负责 SingletonFactory 依赖装配、Nacos、MongoDB、全集群服务发现与优雅停机。
 */
object CommonStart {
    suspend fun start(
        config: RuntimeNodeConfig,
        vararg servicePackages: String,
    ): NodeInfo {
        logger.info { "开始启动公共基础设施: process=${config.nodeName}" }
        ServiceLifecycle.init("chat.common", *servicePackages)
        NacosClient.init(config.nacos)
        Mongo.init(config.mongo)
        Db.start()
        NacosServiceDiscovery.start(NodeKind.entries)
        ServiceLifecycle.start()

        val nodeInfo = NodeInfo.fromRuntimeConfig(config)
        logger.info {
            "公共基础设施启动完成: process=${nodeInfo.processName}, private=${nodeInfo.privateIp}:${nodeInfo.privateRpcPort}"
        }
        return nodeInfo
    }

    suspend fun stop() {
        NacosClient.deregisterCurrentNode()
        ServiceLifecycle.shutdown()
        RpcClient.closeAll()
        Db.reset()
        Mongo.close()
        NacosClient.shutdown()
        logger.info { "公共基础设施已优雅关闭" }
    }
}
