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
     功能：按「命令行参数 > 环境变量 > YAML 默认值」优先级叠加 Nacos 连接覆盖项。
     */
    fun withEnvOverrides(
        cliNacosAddr: String? = null,
        envMap: Map<String, String> = System.getenv(),
    ): NacosConfig {
        // 1. 读取环境变量中的开关、地址、命名空间、分组与鉴权信息
        val envEnabled = envMap["NACOS_ENABLED"]?.toBooleanStrictOrNull()
        val resolvedEnabled = if (envEnabled != null) {
            envEnabled
        } else {
            enabled
        }
        var resolvedHost = nonBlankOrDefault(envMap["NACOS_HOST"], host)
        var resolvedPort = envMap["NACOS_PORT"]?.toIntOrNull() ?: port

        // 2. 若命令行显式传入 --nacos-addr=host:port，则以命令行参数为最高优先级
        if (!cliNacosAddr.isNullOrBlank()) {
            val partList = cliNacosAddr.trim().split(":")
            if (partList.isNotEmpty() && partList[0].isNotBlank()) {
                resolvedHost = partList[0]
            }
            if (partList.size >= 2) {
                val parsedPort = partList[1].toIntOrNull()
                if (parsedPort != null) {
                    resolvedPort = parsedPort
                }
            }
        }

        // 3. 构造并返回最终合并后的 NacosConfig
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
