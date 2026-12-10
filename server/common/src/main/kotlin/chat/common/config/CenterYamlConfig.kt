package chat.common.config

import kotlinx.serialization.Serializable

@Serializable
data class CenterYamlConfig(
    val grpcBasePort: Int = 9200, // center1 = 9201
)
