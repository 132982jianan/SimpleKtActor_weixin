package chat.common.config

import kotlinx.serialization.Serializable

/*
 功能：MongoDB 数据库连接配置（对应 conf/mongo.yml，支持 Nacos 远程下发与环境变量覆盖）。
 */
@Serializable
data class MongoConfig(
    // MongoDB 连接串 URI
    val uri: String = "mongodb://mongodb:37017",
    // 目标业务数据库名称
    val database: String = "chatroom",
) {
    /*
     功能：叠加环境变量 MONGO_URI / MONGO_DATABASE 覆盖当前 MongoDB 配置。
     */
    fun withEnvOverrides(envMap: Map<String, String> = System.getenv()): MongoConfig {
        val envUri = envMap["MONGO_URI"]
        val resolvedUri = if (!envUri.isNullOrBlank()) {
            envUri
        } else {
            uri
        }
        val envDatabase = envMap["MONGO_DATABASE"]
        val resolvedDatabase = if (!envDatabase.isNullOrBlank()) {
            envDatabase
        } else {
            database
        }
        return copy(
            uri = resolvedUri,
            database = resolvedDatabase,
        )
    }
}
