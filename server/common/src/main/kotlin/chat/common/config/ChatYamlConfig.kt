package chat.common.config

import kotlinx.serialization.Serializable

@Serializable
data class ChatYamlConfig(
    val grpcBasePort: Int = 9000, // chat1 = 9001
)
