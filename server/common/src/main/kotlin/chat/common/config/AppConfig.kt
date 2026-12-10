package chat.common.config

import kotlinx.serialization.Serializable

@Serializable
data class AppConfig(
    val nacos: NacosYamlConfig = NacosYamlConfig(),
    val mongo: MongoYamlConfig = MongoYamlConfig(),
    val portal: PortalYamlConfig = PortalYamlConfig(),
    val game: GameYamlConfig = GameYamlConfig(),
    val center: CenterYamlConfig = CenterYamlConfig(),
    val chat: ChatYamlConfig = ChatYamlConfig(),
)
