package chat.common.config

import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import io.github.oshai.kotlinlogging.KotlinLogging
import java.io.File

private val logger = KotlinLogging.logger {}

object ConfigLoader {
    private val yaml = Yaml(configuration = YamlConfiguration(strictMode = false))

    fun load(
        kind: NodeKind,
        id: Int,
        configPath: String? = null,
        cliHttpPort: Int? = null,
        cliWsPort: Int? = null,
        cliGrpcPort: Int? = null,
        cliChatAddr: String? = null,
        cliNacosAddr: String? = null,
        env: Map<String, String> = System.getenv(),
    ): RuntimeNodeConfig {
        // 1. 校验节点编号合法性并加载基础 YAML 配置
        require(id >= 1) { "节点 id 必须 >= 1，当前值: $id" }

        val yamlConfig = loadYamlConfig(configPath ?: env["CHAT_CONFIG"])

        // 2. 读取环境变量中的端口与内外网地址配置
        val envHttpPort = env["CHAT_HTTP_PORT"]?.toIntOrNull()
        val envWsPort = env["CHAT_WS_PORT"]?.toIntOrNull()
        val envGrpcPort = env["CHAT_GRPC_PORT"]?.toIntOrNull()
        val envChatAddr = nonBlankOrNull(env["CHAT_ADDR"])

        val privateIp = nonBlankOrDefault(env["RPC_CONFIG_PRIVATE_IP"], "127.0.0.1")
        val publicIp = nonBlankOrDefault(env["RPC_CONFIG_PUBLIC_IP"], "127.0.0.1")

        // 3. 按「命令行参数 > 环境变量 > YAML 默认值」优先级计算服务端口与地址
        val httpPort = cliHttpPort ?: envHttpPort ?: (yamlConfig.portal.httpBasePort + id)
        val wsPort = cliWsPort ?: envWsPort ?: (yamlConfig.game.wsBasePort + id)
        val defaultGrpcPort = when (kind) {
            NodeKind.chat -> yamlConfig.chat.grpcBasePort + id
            NodeKind.game -> yamlConfig.game.grpcBasePort + id
            NodeKind.center -> yamlConfig.center.grpcBasePort + id
            NodeKind.portal -> 0
        }
        val grpcPort = cliGrpcPort ?: envGrpcPort ?: defaultGrpcPort
        val chatAddr = nonBlankOrNull(cliChatAddr) ?: envChatAddr ?: yamlConfig.game.chatAddr

        // 4. 合并 Nacos 与 MongoDB 配置（支持命令行覆盖 Nacos 地址）
        var nacosHost = nonBlankOrDefault(env["NACOS_HOST"], yamlConfig.nacos.host)
        var nacosPort = env["NACOS_PORT"]?.toIntOrNull() ?: yamlConfig.nacos.port
        if (!cliNacosAddr.isNullOrBlank()) {
            val parts = cliNacosAddr.trim().split(":")
            if (parts.isNotEmpty() && parts[0].isNotBlank()) {
                nacosHost = parts[0]
            }
            if (parts.size >= 2) {
                val parsedPort = parts[1].toIntOrNull()
                if (parsedPort != null) {
                    nacosPort = parsedPort
                }
            }
        }
        val nacosEnabled = env["NACOS_ENABLED"]?.toBooleanStrictOrNull() ?: yamlConfig.nacos.enabled
        val nacosConfig = yamlConfig.nacos.copy(
            enabled = nacosEnabled,
            host = nacosHost,
            port = nacosPort,
            namespace = nonBlankOrDefault(env["NACOS_NAMESPACE"], yamlConfig.nacos.namespace),
            group = nonBlankOrDefault(env["NACOS_GROUP"], yamlConfig.nacos.group),
            username = nonBlankOrDefault(env["NACOS_USERNAME"], yamlConfig.nacos.username),
            password = nonBlankOrDefault(env["NACOS_PASSWORD"], yamlConfig.nacos.password),
        )

        val mongoConfig = yamlConfig.mongo.copy(
            uri = nonBlankOrDefault(env["MONGO_URI"], yamlConfig.mongo.uri),
            database = nonBlankOrDefault(env["MONGO_DATABASE"], yamlConfig.mongo.database),
        )

        // 5. 组装并返回最终的节点运行时配置
        return RuntimeNodeConfig(
            kind = kind,
            id = id,
            privateIp = privateIp,
            publicIp = publicIp,
            httpPort = httpPort,
            wsPort = wsPort,
            grpcPort = grpcPort,
            chatAddr = chatAddr,
            wsPath = yamlConfig.game.wsPath,
            nacos = nacosConfig,
            mongo = mongoConfig,
        )
    }

    private fun loadYamlConfig(explicitPath: String?): AppConfig {
        // 1. 构建外部配置文件候选路径列表（显式指定优先，否则查找默认目录）
        val candidateConfigFileList = buildList {
            if (!explicitPath.isNullOrBlank()) {
                add(File(explicitPath))
            } else {
                add(File("../config/application.yml"))
                add(File("config/application.yml"))
            }
        }

        // 2. 按顺序尝试读取首个可读的外部 YAML 文件
        for (file in candidateConfigFileList) {
            if (file.isFile && file.canRead()) {
                logger.info { "从外部 YAML 加载配置: ${file.absolutePath}" }
                return yaml.decodeFromString(AppConfig.serializer(), file.readText(Charsets.UTF_8))
            }
        }

        if (!explicitPath.isNullOrBlank()) {
            logger.warn { "指定的配置文件不存在，回退到默认配置: $explicitPath" }
        }

        // 3. 外部文件缺失时回退读取 classpath 内置 application.yml，否则返回默认配置
        val stream = ConfigLoader::class.java.classLoader.getResourceAsStream("application.yml")
        if (stream != null) {
            stream.use {
                val text = it.bufferedReader(Charsets.UTF_8).readText()
                return yaml.decodeFromString(AppConfig.serializer(), text)
            }
        }

        return AppConfig()
    }

    private fun nonBlankOrNull(value: String?): String? {
        if (value != null && value.isNotBlank()) {
            return value
        }
        return null
    }

    private fun nonBlankOrDefault(value: String?, defaultValue: String): String {
        if (value != null && value.isNotBlank()) {
            return value
        }
        return defaultValue
    }
}
