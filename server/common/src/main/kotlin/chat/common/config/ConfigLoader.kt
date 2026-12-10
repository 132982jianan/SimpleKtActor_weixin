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
        require(id >= 1) { "节点 id 必须 >= 1，当前值: $id" }

        val yamlConfig = loadYamlConfig(configPath ?: env["CHAT_CONFIG"])

        val envHttpPort = env["CHAT_HTTP_PORT"]?.toIntOrNull()
        val envWsPort = env["CHAT_WS_PORT"]?.toIntOrNull()
        val envGrpcPort = env["CHAT_GRPC_PORT"]?.toIntOrNull()
        val envChatAddr = env["CHAT_ADDR"]?.takeIf { it.isNotBlank() }

        val privateIp = env["RPC_CONFIG_PRIVATE_IP"]?.takeIf { it.isNotBlank() } ?: "127.0.0.1"
        val publicIp = env["RPC_CONFIG_PUBLIC_IP"]?.takeIf { it.isNotBlank() } ?: "127.0.0.1"

        val httpPort = cliHttpPort ?: envHttpPort ?: (yamlConfig.portal.httpBasePort + id)
        val wsPort = cliWsPort ?: envWsPort ?: (yamlConfig.game.wsBasePort + id)
        val defaultGrpcPort = when (kind) {
            NodeKind.chat -> yamlConfig.chat.grpcBasePort + id
            NodeKind.game -> yamlConfig.game.grpcBasePort + id
            NodeKind.center -> yamlConfig.center.grpcBasePort + id
            NodeKind.portal -> 0
        }
        val grpcPort = cliGrpcPort ?: envGrpcPort ?: defaultGrpcPort
        val chatAddr = cliChatAddr?.takeIf { it.isNotBlank() } ?: envChatAddr ?: yamlConfig.game.chatAddr

        var nacosHost = env["NACOS_HOST"]?.takeIf { it.isNotBlank() } ?: yamlConfig.nacos.host
        var nacosPort = env["NACOS_PORT"]?.toIntOrNull() ?: yamlConfig.nacos.port
        if (!cliNacosAddr.isNullOrBlank()) {
            val parts = cliNacosAddr.trim().split(":")
            if (parts.isNotEmpty() && parts[0].isNotBlank()) {
                nacosHost = parts[0]
            }
            if (parts.size >= 2) {
                parts[1].toIntOrNull()?.let { nacosPort = it }
            }
        }
        val nacosEnabled = env["NACOS_ENABLED"]?.toBooleanStrictOrNull() ?: yamlConfig.nacos.enabled
        val nacosConfig = yamlConfig.nacos.copy(
            enabled = nacosEnabled,
            host = nacosHost,
            port = nacosPort,
            namespace = env["NACOS_NAMESPACE"]?.takeIf { it.isNotBlank() } ?: yamlConfig.nacos.namespace,
            group = env["NACOS_GROUP"]?.takeIf { it.isNotBlank() } ?: yamlConfig.nacos.group,
            username = env["NACOS_USERNAME"]?.takeIf { it.isNotBlank() } ?: yamlConfig.nacos.username,
            password = env["NACOS_PASSWORD"]?.takeIf { it.isNotBlank() } ?: yamlConfig.nacos.password,
        )

        val mongoConfig = yamlConfig.mongo.copy(
            enabled = env["MONGO_ENABLED"]?.toBooleanStrictOrNull() ?: yamlConfig.mongo.enabled,
            uri = env["MONGO_URI"]?.takeIf { it.isNotBlank() } ?: yamlConfig.mongo.uri,
            database = env["MONGO_DATABASE"]?.takeIf { it.isNotBlank() } ?: yamlConfig.mongo.database,
        )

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
        val candidates = buildList {
            if (!explicitPath.isNullOrBlank()) {
                add(File(explicitPath))
            } else {
                add(File("../config/application.yml"))
                add(File("config/application.yml"))
            }
        }

        for (file in candidates) {
            if (file.isFile && file.canRead()) {
                logger.info { "从外部 YAML 加载配置: ${file.absolutePath}" }
                return yaml.decodeFromString(AppConfig.serializer(), file.readText(Charsets.UTF_8))
            }
        }

        if (!explicitPath.isNullOrBlank()) {
            logger.warn { "指定的配置文件不存在，回退到默认配置: $explicitPath" }
        }

        val stream = ConfigLoader::class.java.classLoader.getResourceAsStream("application.yml")
        if (stream != null) {
            stream.use {
                val text = it.bufferedReader(Charsets.UTF_8).readText()
                return yaml.decodeFromString(AppConfig.serializer(), text)
            }
        }

        return AppConfig()
    }
}
