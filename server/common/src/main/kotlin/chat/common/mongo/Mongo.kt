package chat.common.mongo

import chat.common.config.MongoYamlConfig
import com.mongodb.ConnectionString
import com.mongodb.MongoClientSettings
import com.mongodb.kotlin.client.coroutine.MongoClient
import com.mongodb.kotlin.client.coroutine.MongoDatabase
import io.github.oshai.kotlinlogging.KotlinLogging
import java.util.concurrent.TimeUnit

private val logger = KotlinLogging.logger {}

/**
 * MongoDB 5.0 协程客户端管理（对齐 SimpleKtActor Mongo，未初始化直接抛异常，不做内存降级）。
 */
object Mongo {
    @Volatile
    private var mongoClient: MongoClient? = null

    @Volatile
    private var mongoDatabase: MongoDatabase? = null

    fun init(config: MongoYamlConfig) {
        // 1. 组装连接串、连接池大小与 Socket 超时参数
        val settings = MongoClientSettings.builder()
            .applyConnectionString(ConnectionString(config.uri))
            .applyToConnectionPoolSettings { pool ->
                pool.maxSize(64)
                pool.minSize(2)
                pool.maxWaitTime(5, TimeUnit.SECONDS)
            }
            .applyToSocketSettings { socket ->
                socket.connectTimeout(10, TimeUnit.SECONDS)
                socket.readTimeout(20, TimeUnit.SECONDS)
            }
            .build()
        // 2. 创建协程 MongoClient 并绑定目标数据库句柄
        val client = MongoClient.create(settings)
        mongoClient = client
        mongoDatabase = client.getDatabase(config.database)
        logger.info { "MongoDB 初始化完成: uri=${config.uri}, database=${config.database}" }
    }

    fun getDatabase(): MongoDatabase {
        val database = mongoDatabase
        if (database == null) {
            throw IllegalStateException("MongoDB 尚未初始化")
        }
        return database
    }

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
}
