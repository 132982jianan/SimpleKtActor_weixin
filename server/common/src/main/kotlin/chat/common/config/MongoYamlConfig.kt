package chat.common.config

import kotlinx.serialization.Serializable

@Serializable
data class MongoYamlConfig(
    val uri: String = "mongodb://127.0.0.1:37017",
    val database: String = "chatroom",
)
