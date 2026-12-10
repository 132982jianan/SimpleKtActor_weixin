package chat.common.config

/**
 * 合并 CLI > 环境变量 > 外部 YAML > 内置默认值后的运行时节点配置。
 */
data class RuntimeNodeConfig(
    val kind: NodeKind,
    val id: Int,
    val privateIp: String,
    val publicIp: String,
    val httpPort: Int,
    val wsPort: Int,
    val grpcPort: Int,
    val chatAddr: String,
    val wsPath: String = "/ws",
    val nacos: NacosYamlConfig = NacosYamlConfig(),
    val mongo: MongoYamlConfig = MongoYamlConfig(),
) {
    val nodeName: String
        get() {
            return "${kind.name}$id"
        }
}
