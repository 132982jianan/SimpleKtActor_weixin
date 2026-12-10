package chat.common.nacos

import chat.common.config.NacosConfig
import com.alibaba.nacos.api.NacosFactory
import com.alibaba.nacos.api.PropertyKeyConst
import com.alibaba.nacos.api.config.ConfigService
import com.alibaba.nacos.api.config.listener.Listener
import com.alibaba.nacos.api.exception.NacosException
import com.alibaba.nacos.api.naming.NamingService
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runInterruptible
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Properties
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executor

private val logger = KotlinLogging.logger {}

/**
 * Nacos 3.1.0 客户端管理（对齐 SimpleKtActor NacosClient）：
 * 封装 NamingService 与 ConfigService，负责等待 Nacos 就绪、默认配置推送、远程配置热监听、节点注册与优雅注销。
 */
object NacosClient {
    // 启动期等待 Nacos 就绪的重试间隔（毫秒）
    private const val STARTUP_RETRY_MILLIS: Long = 3_000L
    // 单次 TCP 端口探测超时时间（毫秒）
    private const val CONNECT_TIMEOUT_MILLIS: Int = 1_000
    // 拉取 Nacos 远程配置超时时间（毫秒）
    private const val GET_CONFIG_TIMEOUT_MILLIS: Long = 3_000L
    // 检查默认配置是否存在的超时时间（毫秒）
    private const val PUBLISH_CHECK_TIMEOUT_MILLIS: Long = 2_000L
    // Nacos 发布 YAML 配置的类型标识
    private const val CONFIG_TYPE_YAML: String = "yaml"

    @Volatile
    var config: NacosConfig = NacosConfig()
        private set

    @Volatile
    var namingService: NamingService? = null
        private set

    @Volatile
    var configService: ConfigService? = null
        private set

    @Volatile
    var currentNode: NodeInfo? = null
        private set

    // 已注册的 Nacos 配置变更监听器映射（dataId -> 监听器列表），停机时统一清理
    private val dataId2ListenerListMap = ConcurrentHashMap<String, CopyOnWriteArrayList<Listener>>()

    /*
     功能：初始化 Nacos NamingService 与 ConfigService 客户端，并循环等待两者均进入 UP 状态。
     */
    suspend fun init(nacosConfig: NacosConfig) {
        // 1. 保存 Nacos 配置，若已禁用则直接跳过初始化
        config = nacosConfig
        if (!nacosConfig.enabled) {
            logger.info { "Nacos 已禁用（NACOS_ENABLED=false），跳过 Nacos 初始化" }
            return
        }

        // 2. 循环探测 Nacos TCP 端口，等待服务端网络监听就绪
        awaitStartup("连接 Nacos ${nacosConfig.serverAddr()}") {
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(nacosConfig.host, nacosConfig.port), CONNECT_TIMEOUT_MILLIS)
                }
                Unit
            } catch (_: IOException) {
                null
            }
        }

        // 3. 组装连接属性并带重试创建 NamingService 与 ConfigService 客户端
        val props = Properties()
        props.setProperty(PropertyKeyConst.SERVER_ADDR, nacosConfig.serverAddr())
        props.setProperty(PropertyKeyConst.NAMESPACE, nacosConfig.namespace)
        if (nacosConfig.username.isNotBlank()) {
            props.setProperty(PropertyKeyConst.USERNAME, nacosConfig.username)
        }
        if (nacosConfig.password.isNotBlank()) {
            props.setProperty(PropertyKeyConst.PASSWORD, nacosConfig.password)
        }

        val createdNamingService = awaitStartup("创建 Nacos NamingService") {
            NacosFactory.createNamingService(props)
        }
        namingService = createdNamingService

        val createdConfigService = awaitStartup("创建 Nacos ConfigService") {
            NacosFactory.createConfigService(props)
        }
        configService = createdConfigService

        // 4. 等待 NamingService 与 ConfigService 状态均变为 UP 后完成初始化
        awaitStartup("等待 Nacos NamingService 与 ConfigService UP") {
            if (createdNamingService.serverStatus == "UP" && createdConfigService.serverStatus == "UP") {
                Unit
            } else {
                null
            }
        }

        logger.info { "Nacos 已就绪（注册中心 + 配置中心）: serverAddr=${nacosConfig.serverAddr()}, group=${nacosConfig.group}" }
    }

    /*
     功能：启动期带重试执行 Nacos 探测、创建或注册操作，遇到协程取消立即向上传播。
     */
    internal suspend fun <T : Any> awaitStartup(operation: String, attempt: () -> T?): T {
        while (true) {
            // 1. 在可中断 IO 线程上执行探测或注册操作，返回非空即表示成功
            try {
                val result = runInterruptible(Dispatchers.IO) { attempt() }
                if (result != null) {
                    return result
                }
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: NacosException) {
                // 2. 捕获启动期异常，非断连/500/503 错误时输出告警日志
                if (ex.errCode != NacosException.CLIENT_DISCONNECT && ex.errCode != 500 && ex.errCode != 503) {
                    logger.warn(ex) { "Nacos 调用异常，将在重试窗口再次尝试（$operation）" }
                }
            } catch (ex: Exception) {
                logger.debug(ex) { "Nacos 尚未就绪（$operation）" }
            }
            // 3. 等待固定重试间隔后进入下一轮探测
            logger.info { "Nacos 尚未就绪，${STARTUP_RETRY_MILLIS / 1000} 秒后重试（$operation）" }
            delay(STARTUP_RETRY_MILLIS)
        }
    }

    /*
     功能：尝试从 Nacos 配置中心拉取指定 dataId 的远程配置文本（未启用或拉取失败时返回 null）。
     */
    fun tryGetConfig(dataId: String): String? {
        val currentConfigService = configService
        if (!config.enabled || currentConfigService == null) {
            return null
        }
        return try {
            currentConfigService.getConfig(dataId, config.group, GET_CONFIG_TIMEOUT_MILLIS)
        } catch (ex: Exception) {
            logger.debug(ex) { "拉取 Nacos 远程配置失败（将回退本地配置）: dataId=$dataId" }
            null
        }
    }

    /*
     功能：将本地内置默认配置推送至 Nacos（如 mongo_default.yml / net_default.yml），仅在远端尚未存在时发布。
     */
    fun tryPublishDefaultConfig(dataId: String, content: String) {
        val currentConfigService = configService
        if (!config.enabled || currentConfigService == null) {
            return
        }
        try {
            val existingContent = currentConfigService.getConfig(dataId, config.group, PUBLISH_CHECK_TIMEOUT_MILLIS)
            if (existingContent.isNullOrBlank()) {
                val published = currentConfigService.publishConfig(dataId, config.group, content, CONFIG_TYPE_YAML)
                if (published) {
                    logger.info { "已推送默认配置模板到 Nacos: dataId=$dataId, group=${config.group}" }
                }
            }
        } catch (ex: Exception) {
            logger.warn(ex) { "推送默认配置模板到 Nacos 失败（忽略继续启动）: dataId=$dataId" }
        }
    }

    /*
     功能：向 Nacos 配置中心注册指定 dataId 的实时变更监听器，支持控制台修改后自动热通知。
     */
    fun addConfigListener(dataId: String, onChanged: (String) -> Unit) {
        val currentConfigService = configService
        if (!config.enabled || currentConfigService == null) {
            return
        }
        val listener = object : Listener {
            override fun getExecutor(): Executor? {
                return null
            }

            override fun receiveConfigInfo(configInfo: String?) {
                if (configInfo.isNullOrBlank()) {
                    logger.warn { "收到空的 Nacos 配置变更通知，忽略: dataId=$dataId" }
                    return
                }
                try {
                    onChanged(configInfo)
                } catch (ex: Exception) {
                    logger.error(ex) { "处理 Nacos 配置热更新回调异常: dataId=$dataId" }
                }
            }
        }
        try {
            currentConfigService.addListener(dataId, config.group, listener)
            val listenerList = dataId2ListenerListMap.computeIfAbsent(dataId) { CopyOnWriteArrayList() }
            listenerList.add(listener)
            logger.info { "已注册 Nacos 配置热监听: dataId=$dataId, group=${config.group}" }
        } catch (ex: Exception) {
            logger.warn(ex) { "注册 Nacos 配置监听器失败: dataId=$dataId" }
        }
    }

    /*
     功能：向 Nacos 注册当前服务节点的临时实例信息。
     */
    suspend fun registerCurrentNode(nodeInfo: NodeInfo) {
        // 1. Nacos 未启用时仅记录本地当前节点元信息后返回
        if (!config.enabled) {
            currentNode = nodeInfo
            return
        }
        // 2. 校验 NamingService 已初始化并带重试注册当前节点临时实例
        val currentNamingService = namingService
        if (currentNamingService == null) {
            throw IllegalStateException("Nacos NamingService 未初始化")
        }
        awaitStartup("注册节点 ${nodeInfo.processName}") {
            currentNamingService.registerInstance(nodeInfo.kind.name, config.group, nodeInfo.toNacosInstance())
            Unit
        }
        // 3. 缓存已注册节点信息并输出注册完成日志
        currentNode = nodeInfo
        logger.info {
            "Nacos 节点注册成功: process=${nodeInfo.processName}, private=${nodeInfo.privateIp}:${nodeInfo.privateRpcPort}, " +
                "public=${nodeInfo.publicIp}, wsPort=${nodeInfo.publicWsPort}, httpPort=${nodeInfo.publicHttpPort}"
        }
    }

    /*
     功能：从 Nacos 注销当前服务节点实例。
     */
    fun deregisterCurrentNode() {
        // 1. 取出并清空当前节点引用，未注册或客户端未就绪时直接返回
        val node = currentNode
        if (node == null) {
            return
        }
        currentNode = null
        val currentNamingService = namingService
        if (currentNamingService == null) {
            return
        }
        // 2. 向 Nacos 注销当前节点实例并兜底捕获异常
        try {
            currentNamingService.deregisterInstance(node.kind.name, config.group, node.toNacosInstance())
            logger.info { "Nacos 节点已注销: process=${node.processName}" }
        } catch (ex: Exception) {
            logger.warn(ex) { "Nacos 节点注销失败: process=${node.processName}" }
        }
    }

    /*
     功能：注销本节点、移除全部配置监听器并优雅关闭 Nacos NamingService 与 ConfigService。
     */
    fun shutdown() {
        // 1. 先从注册中心注销本节点实例
        deregisterCurrentNode()

        // 2. 移除所有已注册的配置变更监听器并关闭 ConfigService
        val currentConfigService = configService
        configService = null
        if (currentConfigService != null) {
            for ((dataId, listenerList) in dataId2ListenerListMap) {
                for (listener in listenerList) {
                    try {
                        currentConfigService.removeListener(dataId, config.group, listener)
                    } catch (ex: Exception) {
                        logger.warn(ex) { "移除 Nacos 配置监听器异常: dataId=$dataId" }
                    }
                }
            }
            dataId2ListenerListMap.clear()
            try {
                currentConfigService.shutDown()
            } catch (ex: Exception) {
                logger.warn(ex) { "关闭 Nacos ConfigService 异常" }
            }
        } else {
            dataId2ListenerListMap.clear()
        }

        // 3. 关闭 NamingService
        val currentNamingService = namingService
        namingService = null
        try {
            currentNamingService?.shutDown()
        } catch (ex: Exception) {
            logger.warn(ex) { "关闭 Nacos NamingService 异常" }
        }
    }
}
