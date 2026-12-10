package chat.common.config

import kotlinx.serialization.Serializable

@Serializable
data class NacosYamlConfig(
    val enabled: Boolean = true,
    val host: String = "127.0.0.1",
    val port: Int = 38848,
    val namespace: String = "public",
    val group: String = "DEFAULT_GROUP",
    val username: String = "nacos",
    val password: String = "nacos123abc#",
) {
    fun serverAddr(): String {
        return "$host:$port"
    }
}
