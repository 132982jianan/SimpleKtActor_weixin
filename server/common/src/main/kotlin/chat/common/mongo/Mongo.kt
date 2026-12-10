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
 * MongoDB 5.0 协程客户端管理（对齐 SimpleKtActor Mongo）。
 */
object Mongo {
    @Volatile
    private var mongoClient: MongoClient? = null

    @Volatile
    private var mongoDatabase: MongoDatabase? = null

    fun isEnabled(): Boolean = mongoDatabase != null

    fun init(config: MongoYamlConfig) {
        if (!config.enabled) {
            logger.info { "MongoDB 已禁用（MONGO_ENABLED=false），将使用内存回退存储" }
            return
        }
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
        val client = MongoClient.create(settings)
        mongoClient = client
        mongoDatabase = client.getDatabase(config.database)
        logger.info { "MongoDB 初始化完成: uri=${config.uri}, database=${config.database}" }
    }

    fun getDatabase(): MongoDatabase =
        mongoDatabase ?: throw IllegalStateException("MongoDB 尚未初始化")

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
