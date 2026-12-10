package chat.common.mongo

import chat.common.config.MongoYamlConfig
import com.mongodb.ConnectionString
import com.mongodb.MongoClientSettings
import com.mongodb.kotlin.client.coroutine.MongoClient
import com.mongodb.kotlin.client.coroutine.MongoDatabase
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runInterruptible
import org.bson.Document
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

private val logger = KotlinLogging.logger {}

/**
 * MongoDB 5.0 协程客户端管理（对齐 SimpleKtActor Mongo，未初始化直接抛异常，不做内存降级；
 * 启动期参考 NacosClient 增加 TCP 探测与 ping 重试，避免容器冷启动阶段 MongoDB 尚未监听时直接刷错或失败）。
 */
object Mongo {
    // 启动期等待 MongoDB 就绪的重试间隔（毫秒）
    private const val STARTUP_RETRY_MILLIS: Long = 3_000L
    // 单次 TCP 端口探测超时时间（毫秒）
    private const val CONNECT_TIMEOUT_MILLIS: Int = 1_000
    // MongoDB 默认端口（URI 未显式指定端口时使用）
    private const val DEFAULT_MONGO_PORT: Int = 27017
    // 启动期连接池最大连接数
    private const val POOL_MAX_SIZE: Int = 64
    // 启动期连接池最小空闲连接数
    private const val POOL_MIN_SIZE: Int = 2
    // 连接池获取连接最大等待时间（秒）
    private const val POOL_MAX_WAIT_SEC: Long = 5L
    // Socket 建立连接超时时间（秒）
    private const val SOCKET_CONNECT_TIMEOUT_SEC: Long = 10L
    // Socket 读取超时时间（秒）
    private const val SOCKET_READ_TIMEOUT_SEC: Long = 20L
    // 驱动选主与 ping 检测超时时间（秒）
    private const val SERVER_SELECTION_TIMEOUT_SEC: Long = 5L

    @Volatile
    private var mongoClient: MongoClient? = null

    @Volatile
    private var mongoDatabase: MongoDatabase? = null

    /*
     功能：等待 MongoDB 端口监听与 ping 校验通过后再完成协程客户端初始化，避免基础设施未就绪时直接失败。
     */
    suspend fun init(config: MongoYamlConfig) {
        // 1. 解析连接串中的节点地址并循环探测 TCP 端口，直到至少一个节点接受连接
        val connectionString = ConnectionString(config.uri)
        val seedEndpointList = parseSeedEndpoints(connectionString)
        if (seedEndpointList.isNotEmpty()) {
            awaitStartup("连接 MongoDB ${config.uri}") {
                val reachable = runInterruptible(Dispatchers.IO) {
                    isAnyEndpointReachable(seedEndpointList)
                }
                if (reachable) {
                    Unit
                } else {
                    null
                }
            }
        }

        // 2. 组装连接串、连接池大小、选主超时与 Socket 超时参数并创建协程 MongoClient
        val mongoClientSettings = MongoClientSettings.builder()
            .applyConnectionString(connectionString)
            .applyToClusterSettings { cluster ->
                cluster.serverSelectionTimeout(SERVER_SELECTION_TIMEOUT_SEC, TimeUnit.SECONDS)
            }
            .applyToConnectionPoolSettings { pool ->
                pool.maxSize(POOL_MAX_SIZE)
                pool.minSize(POOL_MIN_SIZE)
                pool.maxWaitTime(POOL_MAX_WAIT_SEC, TimeUnit.SECONDS)
            }
            .applyToSocketSettings { socket ->
                socket.connectTimeout(SOCKET_CONNECT_TIMEOUT_SEC, TimeUnit.SECONDS)
                socket.readTimeout(SOCKET_READ_TIMEOUT_SEC, TimeUnit.SECONDS)
            }
            .build()
        val createdMongoClient = MongoClient.create(mongoClientSettings)
        val targetDatabase = createdMongoClient.getDatabase(config.database)

        // 3. 循环执行 ping 命令确认 MongoDB 可正常读写，取消或异常中止时安全释放临时客户端
        try {
            awaitStartup("校验 MongoDB ping（database=${config.database}）") {
                targetDatabase.runCommand(Document("ping", 1))
                Unit
            }
        } catch (ex: Throwable) {
            try {
                createdMongoClient.close()
            } catch (_: Exception) {
            }
            throw ex
        }

        // 4. 校验通过后发布全局客户端与数据库句柄
        mongoClient = createdMongoClient
        mongoDatabase = targetDatabase
        logger.info { "MongoDB 已就绪: uri=${config.uri}, database=${config.database}" }
    }

    /*
     功能：获取已初始化的 MongoDatabase 句柄；未初始化时立即抛异常（Fail-Fast）。
     */
    fun getDatabase(): MongoDatabase {
        val database = mongoDatabase
        if (database == null) {
            throw IllegalStateException("MongoDB 尚未初始化")
        }
        return database
    }

    /*
     功能：关闭当前 MongoClient 并清空全局引用。
     */
    fun close() {
        val client = mongoClient
        mongoClient = null
        mongoDatabase = null
        try {
            client?.close()
            if (client != null) {
                logger.info { "MongoDB 连接已关闭" }
            }
        } catch (ex: Exception) {
            logger.warn(ex) { "关闭 MongoDB 连接异常" }
        }
    }

    /*
     功能：启动期带固定间隔无限重试辅助方法（对齐 NacosClient.awaitStartup），遇到协程取消立即向上传播。
     */
    private suspend fun <T : Any> awaitStartup(operation: String, attempt: suspend () -> T?): T {
        while (true) {
            // 1. 执行单次探测或 ping 校验，返回非空结果即视为就绪
            try {
                val result = attempt()
                if (result != null) {
                    return result
                }
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                logger.warn { "MongoDB 尚未就绪（$operation）: ${ex.message}" }
            }
            // 2. 等待固定重试间隔后进入下一轮重试
            logger.info { "MongoDB 尚未就绪，${STARTUP_RETRY_MILLIS / 1000} 秒后重试（$operation）" }
            delay(STARTUP_RETRY_MILLIS)
        }
    }

    /*
     功能：从 MongoDB ConnectionString 解析所有种子节点的 (host, port) 地址列表（兼容 IPv4 与 IPv6）。
     */
    private fun parseSeedEndpoints(connectionString: ConnectionString): List<InetSocketAddress> {
        val endpointList = mutableListOf<InetSocketAddress>()
        for (rawHost in connectionString.hosts) {
            val trimmedHost = rawHost.trim()
            if (trimmedHost.isEmpty()) {
                continue
            }
            val parsedEndpoint = parseSingleEndpoint(trimmedHost)
            if (parsedEndpoint != null) {
                endpointList.add(parsedEndpoint)
            }
        }
        return endpointList
    }

    /*
     功能：将单个 host[:port] 字符串解析为未立即 DNS 解析的 InetSocketAddress。
     */
    private fun parseSingleEndpoint(rawEndpoint: String): InetSocketAddress? {
        if (rawEndpoint.startsWith("[")) {
            val closeBracketIndex = rawEndpoint.indexOf(']')
            if (closeBracketIndex <= 1) {
                return null
            }
            val host = rawEndpoint.substring(1, closeBracketIndex)
            val portPart = rawEndpoint.substring(closeBracketIndex + 1)
            val port = if (portPart.startsWith(":")) {
                portPart.substring(1).toIntOrNull() ?: DEFAULT_MONGO_PORT
            } else {
                DEFAULT_MONGO_PORT
            }
            return InetSocketAddress.createUnresolved(host, port)
        }
        val colonIndex = rawEndpoint.lastIndexOf(':')
        if (colonIndex > 0) {
            val host = rawEndpoint.substring(0, colonIndex)
            val port = rawEndpoint.substring(colonIndex + 1).toIntOrNull() ?: DEFAULT_MONGO_PORT
            return InetSocketAddress.createUnresolved(host, port)
        }
        return InetSocketAddress.createUnresolved(rawEndpoint, DEFAULT_MONGO_PORT)
    }

    /*
     功能：依次探测种子节点 TCP 端口，任意一个节点建立 TCP 连接成功即返回 true。
     */
    private fun isAnyEndpointReachable(endpointList: List<InetSocketAddress>): Boolean {
        for (endpoint in endpointList) {
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(endpoint.hostString, endpoint.port), CONNECT_TIMEOUT_MILLIS)
                }
                return true
            } catch (_: IOException) {
                // 当前节点尚未监听，继续尝试列表中的下一个种子节点
            }
        }
        return false
    }
}
