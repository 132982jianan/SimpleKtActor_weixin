package chat.common

import chat.common.config.NodeKind
import chat.common.config.RuntimeNodeConfig
import chat.common.constant.PackageConstant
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
        // 1. 扫描并初始化公共与业务单例服务
        ServiceLifecycle.init(PackageConstant.COMMON_SERVICES, *servicePackages)
        // 2. 初始化 Nacos 与 MongoDB 客户端，并创建业务集合及索引
        NacosClient.init(config.nacos)
        Mongo.init(config.mongo)
        Db.start()
        // 3. 启动全集群节点服务发现并执行单例启动后回调
        NacosServiceDiscovery.start(NodeKind.entries)
        ServiceLifecycle.start()

        // 4. 构建并返回当前节点运行时元信息
        val nodeInfo = NodeInfo.fromRuntimeConfig(config)
        logger.info {
            "公共基础设施启动完成: process=${nodeInfo.processName}, private=${nodeInfo.privateIp}:${nodeInfo.privateRpcPort}"
        }
        return nodeInfo
    }

    suspend fun stop() {
        // 1. 先从 Nacos 注销当前节点，停止接收新流量
        NacosClient.deregisterCurrentNode()
        // 2. 逆序关闭全部托管单例服务
        ServiceLifecycle.shutdown()
        // 3. 关闭所有出站 gRPC 通道与 MongoDB 连接
        RpcClient.closeAll()
        Mongo.close()
        // 4. 关闭 Nacos 客户端
        NacosClient.shutdown()
        logger.info { "公共基础设施已优雅关闭" }
    }
}
