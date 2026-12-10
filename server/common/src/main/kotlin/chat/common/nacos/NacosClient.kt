package chat.common.nacos

import chat.common.config.NacosYamlConfig
import com.alibaba.nacos.api.NacosFactory
import com.alibaba.nacos.api.PropertyKeyConst
import com.alibaba.nacos.api.exception.NacosException
import com.alibaba.nacos.api.naming.NamingService
import io.github.oshai.kotlinlogging.KotlinLogging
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
        config = nacosConfig
        if (!nacosConfig.enabled) {
            logger.info { "Nacos 已禁用（NACOS_ENABLED=false），跳过 Nacos 初始化" }
            return
        }

        awaitStartup("连接 Nacos ${nacosConfig.serverAddr()}") {
            try {
                Socket().use { it.connect(InetSocketAddress(nacosConfig.host, nacosConfig.port), CONNECT_TIMEOUT_MILLIS) }
                Unit
            } catch (_: IOException) {
                null
            }
        }

        val props = Properties().apply {
            setProperty(PropertyKeyConst.SERVER_ADDR, nacosConfig.serverAddr())
            setProperty(PropertyKeyConst.NAMESPACE, nacosConfig.namespace)
            if (nacosConfig.username.isNotBlank()) {
                setProperty(PropertyKeyConst.USERNAME, nacosConfig.username)
            }
            if (nacosConfig.password.isNotBlank()) {
                setProperty(PropertyKeyConst.PASSWORD, nacosConfig.password)
            }
        }

        val naming = awaitStartup("创建 Nacos NamingService") { NacosFactory.createNamingService(props) }
        namingService = naming

        awaitStartup("等待 Nacos NamingService UP") {
            if (naming.serverStatus == "UP") Unit else null
        }

        logger.info { "Nacos 已就绪: serverAddr=${nacosConfig.serverAddr()}, group=${nacosConfig.group}" }
    }

    internal suspend fun <T : Any> awaitStartup(operation: String, attempt: () -> T?): T {
        while (true) {
            try {
                val result = runInterruptible(Dispatchers.IO) { attempt() }
                if (result != null) {
                    return result
                }
            } catch (ex: NacosException) {
                if (ex.errCode != NacosException.CLIENT_DISCONNECT && ex.errCode != 500 && ex.errCode != 503) {
                    logger.warn(ex) { "Nacos 调用异常，将在重试窗口再次尝试（$operation）" }
                }
            } catch (ex: Exception) {
                logger.debug(ex) { "Nacos 尚未就绪（$operation）" }
            }
            logger.info { "Nacos 尚未就绪，${STARTUP_RETRY_MILLIS / 1000} 秒后重试（$operation）" }
            delay(STARTUP_RETRY_MILLIS)
        }
    }

    suspend fun registerCurrentNode(nodeInfo: NodeInfo) {
        if (!config.enabled) {
            currentNode = nodeInfo
            return
        }
        val naming = namingService ?: throw IllegalStateException("Nacos NamingService 未初始化")
        awaitStartup("注册节点 ${nodeInfo.processName}") {
            naming.registerInstance(nodeInfo.kind.name, config.group, nodeInfo.toNacosInstance())
            Unit
        }
        currentNode = nodeInfo
        logger.info {
            "Nacos 节点注册成功: process=${nodeInfo.processName}, private=${nodeInfo.privateIp}:${nodeInfo.privateRpcPort}, " +
                "public=${nodeInfo.publicIp}, wsPort=${nodeInfo.publicWsPort}, httpPort=${nodeInfo.publicHttpPort}"
        }
    }

    fun deregisterCurrentNode() {
        val node = currentNode ?: return
        currentNode = null
        val naming = namingService ?: return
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
