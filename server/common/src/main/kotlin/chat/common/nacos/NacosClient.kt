package chat.common.nacos

import chat.common.config.NacosYamlConfig
import com.alibaba.nacos.api.NacosFactory
import com.alibaba.nacos.api.PropertyKeyConst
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

private val logger = KotlinLogging.logger {}

/**
 * Nacos 3.1.0 客户端管理（参考 SimpleKtActor NacosClient）：
 * 封装 NamingService，负责等待 Nacos 就绪、注册本节点与优雅注销。
 */
object NacosClient {
    private const val STARTUP_RETRY_MILLIS = 3_000L
    private const val CONNECT_TIMEOUT_MILLIS = 1_000

    @Volatile
    var config: NacosYamlConfig = NacosYamlConfig()
        private set

    @Volatile
    var namingService: NamingService? = null
        private set

    @Volatile
    var currentNode: NodeInfo? = null
        private set

    suspend fun init(nacosConfig: NacosYamlConfig) {
        // 1. 保存 Nacos 配置，若已禁用则直接跳过初始化
        config = nacosConfig
        if (!nacosConfig.enabled) {
            logger.info { "Nacos 已禁用（NACOS_ENABLED=false），跳过 Nacos 初始化" }
            return
        }

        // 2. 循环探测 Nacos TCP 端口，等待服务端网络监听就绪
        awaitStartup("连接 Nacos ${nacosConfig.serverAddr()}") {
            try {
                Socket().use { it.connect(InetSocketAddress(nacosConfig.host, nacosConfig.port), CONNECT_TIMEOUT_MILLIS) }
                Unit
            } catch (_: IOException) {
                null
            }
        }

        // 3. 组装连接属性并带重试创建 NamingService 客户端
        val props = Properties()
        props.setProperty(PropertyKeyConst.SERVER_ADDR, nacosConfig.serverAddr())
        props.setProperty(PropertyKeyConst.NAMESPACE, nacosConfig.namespace)
        if (nacosConfig.username.isNotBlank()) {
            props.setProperty(PropertyKeyConst.USERNAME, nacosConfig.username)
        }
        if (nacosConfig.password.isNotBlank()) {
            props.setProperty(PropertyKeyConst.PASSWORD, nacosConfig.password)
        }

        val naming = awaitStartup("创建 Nacos NamingService") { NacosFactory.createNamingService(props) }
        namingService = naming

        // 4. 等待 NamingService 状态变为 UP 后完成初始化
        awaitStartup("等待 Nacos NamingService UP") {
            if (naming.serverStatus == "UP") {
                Unit
            } else {
                null
            }
        }

        logger.info { "Nacos 已就绪: serverAddr=${nacosConfig.serverAddr()}, group=${nacosConfig.group}" }
    }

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

    suspend fun registerCurrentNode(nodeInfo: NodeInfo) {
        // 1. Nacos 未启用时仅记录本地当前节点元信息后返回
        if (!config.enabled) {
            currentNode = nodeInfo
            return
        }
        // 2. 校验 NamingService 已初始化并带重试注册当前节点临时实例
        val naming = namingService
        if (naming == null) {
            throw IllegalStateException("Nacos NamingService 未初始化")
        }
        awaitStartup("注册节点 ${nodeInfo.processName}") {
            naming.registerInstance(nodeInfo.kind.name, config.group, nodeInfo.toNacosInstance())
            Unit
        }
        // 3. 缓存已注册节点信息并输出注册完成日志
        currentNode = nodeInfo
        logger.info {
            "Nacos 节点注册成功: process=${nodeInfo.processName}, private=${nodeInfo.privateIp}:${nodeInfo.privateRpcPort}, " +
                "public=${nodeInfo.publicIp}, wsPort=${nodeInfo.publicWsPort}, httpPort=${nodeInfo.publicHttpPort}"
        }
    }

    fun deregisterCurrentNode() {
        // 1. 取出并清空当前节点引用，未注册或客户端未就绪时直接返回
        val node = currentNode
        if (node == null) {
            return
        }
        currentNode = null
        val naming = namingService
        if (naming == null) {
            return
        }
        // 2. 向 Nacos 注销当前节点实例并兜底捕获异常
        try {
            naming.deregisterInstance(node.kind.name, config.group, node.toNacosInstance())
            logger.info { "Nacos 节点已注销: process=${node.processName}" }
        } catch (ex: Exception) {
            logger.warn(ex) { "Nacos 节点注销失败: ${node.processName}" }
        }
    }

    fun shutdown() {
        deregisterCurrentNode()
        val naming = namingService
        namingService = null
        try {
            naming?.shutDown()
        } catch (ex: Exception) {
            logger.warn(ex) { "关闭 Nacos NamingService 异常" }
        }
    }
}
