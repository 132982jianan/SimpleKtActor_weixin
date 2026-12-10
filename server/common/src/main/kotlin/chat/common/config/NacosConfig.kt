package chat.common.config

import kotlinx.serialization.Serializable

/*
 功能：Nacos 注册中心与配置中心连接配置（对应 conf/nacos.yml），支持环境变量与命令行地址覆盖。
 */
@Serializable
data class NacosConfig(
    // 是否启用 Nacos（默认 true；本地单测可设为 false）
    val enabled: Boolean = true,
    // Nacos 服务端主机名或 IP
    val host: String = "nacos",
    // Nacos 服务端 HTTP 端口
    val port: Int = 38848,
    // Nacos 命名空间 ID
    val namespace: String = "public",
    // Nacos 服务与配置分组名称
    val group: String = "DEFAULT_GROUP",
    // Nacos 鉴权用户名
    val username: String = "nacos",
    // Nacos 鉴权密码
    val password: String = "nacos",
) {
    /*
     功能：按「环境变量 > YAML 默认值」优先级叠加 Nacos 连接覆盖项。
     */
    fun withEnvOverrides(envMap: Map<String, String> = System.getenv()): NacosConfig {
        val envEnabled = envMap["NACOS_ENABLED"]?.toBooleanStrictOrNull()
        val resolvedEnabled = if (envEnabled != null) {
            envEnabled
        } else {
            enabled
        }
        val resolvedHost = nonBlankOrDefault(envMap["NACOS_HOST"], host)
        val resolvedPort = envMap["NACOS_PORT"]?.toIntOrNull() ?: port

        return copy(
            enabled = resolvedEnabled,
            host = resolvedHost,
            port = resolvedPort,
            namespace = nonBlankOrDefault(envMap["NACOS_NAMESPACE"], namespace),
            group = nonBlankOrDefault(envMap["NACOS_GROUP"], group),
            username = nonBlankOrDefault(envMap["NACOS_USERNAME"], username),
            password = nonBlankOrDefault(envMap["NACOS_PASSWORD"], password),
        )
    }

    /*
     功能：组装 host:port 格式的 Nacos 服务端地址字符串。
     */
    fun serverAddr(): String {
        return "$host:$port"
    }

    private fun nonBlankOrDefault(value: String?, defaultValue: String): String {
        if (value != null && value.isNotBlank()) {
            return value
        }
        return defaultValue
    }
}
