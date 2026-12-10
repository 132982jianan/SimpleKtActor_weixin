package chat.common

import chat.common.config.ConfigLoader
import chat.common.config.MongoConfig
import chat.common.config.NacosConfig
import chat.common.config.NetConfig
import chat.common.config.NodeKind
import chat.common.config.NodeLaunchArgs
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
 * 统一负责 SingletonFactory 依赖装配、Nacos 注册与配置中心（含 *_default.yml 推送与热监听）、MongoDB、全集群服务发现与优雅停机。
 */
object CommonStart {
    // 当前节点生效的 Nacos 配置
    @Volatile
    lateinit var nacosConfig: NacosConfig
        private set

    // 当前节点生效的网络与端口基准配置（支持 Nacos 热更新 net.yml）
    @Volatile
    lateinit var netConfig: NetConfig
        private set

    // 当前节点生效的 MongoDB 配置（支持 Nacos 热更新 mongo.yml）
    @Volatile
    lateinit var mongoConfig: MongoConfig
        private set

    // 当前节点最终合并后的运行时配置
    @Volatile
    lateinit var runtimeNodeConfig: RuntimeNodeConfig
        private set

    /*
     功能：初始化 SingletonFactory、Nacos 注册/配置中心、远程 YAML 配置加载与热监听、MongoDB、服务发现与业务生命周期。
     */
    suspend fun start(
        launchArgs: NodeLaunchArgs,
        vararg servicePackages: String,
    ): NodeInfo {
        logger.info { "开始启动公共基础设施: process=${launchArgs.nodeName}" }

        // 1. 扫描并初始化公共与本节点业务单例服务（SingletonFactory）
        ServiceLifecycle.init(PackageConstant.COMMON_SERVICES, *servicePackages)

        // 2. 先从本地 conf/nacos.yml 加载 Nacos 配置并初始化 Nacos 注册中心 + 配置中心
        nacosConfig = ConfigLoader.loadLocal<NacosConfig>("nacos", launchArgs.confDir)
            .withEnvOverrides(cliNacosAddr = launchArgs.cliNacosAddr)
        NacosClient.init(nacosConfig)

        // 3. 从 Nacos 配置中心加载 net.yml 与 mongo.yml（自动推送 *_default.yml 模板并注册热更新监听）
        netConfig = ConfigLoader.load<NetConfig>(
            name = "net",
            explicitConfDir = launchArgs.confDir,
            onReload = { updatedNetConfig ->
                netConfig = updatedNetConfig
                logger.info { "Nacos 配置热更新 net.yml 已应用: $updatedNetConfig" }
            },
        )
        mongoConfig = ConfigLoader.load<MongoConfig>(
            name = "mongo",
            explicitConfDir = launchArgs.confDir,
            onReload = { updatedMongoConfig ->
                mongoConfig = updatedMongoConfig.withEnvOverrides()
                logger.info { "Nacos 配置热更新 mongo.yml 已应用: database=${mongoConfig.database}, uri=${mongoConfig.uri}" }
            },
        ).withEnvOverrides()

        // 4. 合并构建当前节点运行时配置与节点元信息
        runtimeNodeConfig = ConfigLoader.buildRuntimeNodeConfig(
            launchArgs = launchArgs,
            nacosConfig = nacosConfig,
            netConfig = netConfig,
            mongoConfig = mongoConfig,
        )

        // 5. 等待 MongoDB 就绪并初始化集合与索引
        Mongo.init(mongoConfig)
        Db.start()

        // 6. 启动全集群节点服务发现并执行单例启动后回调
        NacosServiceDiscovery.start(NodeKind.entries)
        ServiceLifecycle.start()

        // 7. 构建并返回当前节点运行时元信息
        val nodeInfo = NodeInfo.fromRuntimeConfig(runtimeNodeConfig)
        logger.info {
            "公共基础设施启动完成: process=${nodeInfo.processName}, private=${nodeInfo.privateIp}:${nodeInfo.privateRpcPort}"
        }
        return nodeInfo
    }

    /*
     功能：按逆序优雅注销本节点、关闭托管单例、释放 RPC/MongoDB 连接与 Nacos 客户端。
     */
    suspend fun stop() {
        // 1. 先从 Nacos 注销当前节点，停止接收新流量
        NacosClient.deregisterCurrentNode()
        // 2. 逆序关闭全部托管单例服务
        ServiceLifecycle.shutdown()
        // 3. 关闭所有出站 gRPC 通道与 MongoDB 连接
        RpcClient.closeAll()
        Mongo.close()
        // 4. 关闭 Nacos 注册与配置中心客户端（含移除配置监听器）
        NacosClient.shutdown()
        logger.info { "公共基础设施已优雅关闭" }
    }
}
