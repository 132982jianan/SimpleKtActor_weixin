package chat.common.config

import kotlinx.serialization.Serializable

@Serializable
data class PortalYamlConfig(
    val httpBasePort: Int = 8079, // portal1 = 8080
)
