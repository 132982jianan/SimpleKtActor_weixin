package chat.common.config

import kotlinx.serialization.Serializable

@Serializable
data class GameYamlConfig(
    val wsBasePort: Int = 8080,   // game1 = 8081, game2 = 8082
    val grpcBasePort: Int = 9100, // game1 = 9101, game2 = 9102
    val wsPath: String = "/ws",
    val chatAddr: String = "",    // 空表示优先通过 Nacos 发现 chat 节点，非空则显式指定
)
