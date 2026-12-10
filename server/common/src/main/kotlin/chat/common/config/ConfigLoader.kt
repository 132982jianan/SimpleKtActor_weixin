package chat.common.config

import chat.common.nacos.NacosClient
import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer
import java.io.File
import java.util.concurrent.ConcurrentHashMap

private val logger = KotlinLogging.logger {}

/**
 * 分层配置加载器（对齐 SimpleKtActor ConfigLoader，并支持 Nacos 配置热更新监听）：
 * 1. Nacos 远程配置优先（dataId = <name>.yml）
 * 2. 启动时自动将本地 conf/<name>.yml 推送为 Nacos 默认模板（dataId = <name>_default.yml）
 * 3. 本地兜底顺序：显式 --conf-dir -> ../conf/<name>.yml -> conf/<name>.yml -> classpath conf/<name>.yml
 * 4. 自动向 Nacos 注册 <name>.yml 监听器，支持控制台修改配置后热更新缓存并回调业务
 */
object ConfigLoader {
    // 配置文件默认所在目录名
    private const val CONFIG_DIR_NAME: String = "conf"
    // 配置文件标准后缀
    private const val YAML_SUFFIX: String = ".yml"
    // 推送到 Nacos 的默认模板后缀
    private const val DEFAULT_YAML_SUFFIX: String = "_default.yml"

    // 宽容模式 YAML 解析器（忽略未知字段便于版本演进）
    val yaml: Yaml = Yaml(
        configuration = YamlConfiguration(
            strictMode = false,
        ),
    )

    // 按配置名缓存的最新已解析配置对象（支持 Nacos 热更新后实时读取）
    private val configName2LatestConfigMap = ConcurrentHashMap<String, Any>()

    /*
     功能：仅从本地文件或 classpath conf/<name>.yml 加载配置（用于尚未连接 Nacos 前加载 nacos.yml）。
     */
    inline fun <reified T : Any> loadLocal(name: String, explicitConfDir: String? = null): T {
        return loadLocal(name, serializer(), explicitConfDir)
    }

    /*
     功能：仅从本地文件或 classpath conf/<name>.yml 反序列化配置对象。
     */
    fun <T : Any> loadLocal(
        name: String,
        serializer: KSerializer<T>,
        explicitConfDir: String? = null,
    ): T {
        val localRawText = readLocalText(name, explicitConfDir)
        val parsedConfig = yaml.decodeFromString(serializer, localRawText)
        configName2LatestConfigMap[name] = parsedConfig
        return parsedConfig
    }

    /*
     功能：按「Nacos 远程配置 > 本地 conf/<name>.yml」优先级加载配置，推送 <name>_default.yml 默认模板并注册热更新监听。
     */
    inline fun <reified T : Any> load(
        name: String,
        explicitConfDir: String? = null,
        noinline onReload: ((T) -> Unit)? = null,
    ): T {
        return load(name, serializer(), explicitConfDir, onReload)
    }

    /*
     功能：分层加载指定名称 YAML 配置，自动推送 <name>_default.yml 到 Nacos，并监听 <name>.yml 热变更。
     */
    fun <T : Any> load(
        name: String,
        serializer: KSerializer<T>,
        explicitConfDir: String? = null,
        onReload: ((T) -> Unit)? = null,
    ): T {
        val dataId = "$name$YAML_SUFFIX"
        val defaultDataId = "$name$DEFAULT_YAML_SUFFIX"

        // 1. 读取本地默认配置文本并推送 <name>_default.yml 模板到 Nacos（若远端尚不存在）
        val localRawText = readLocalText(name, explicitConfDir)
        NacosClient.tryPublishDefaultConfig(defaultDataId, localRawText)

        // 2. 优先拉取并解析 Nacos 远程 <name>.yml 配置；缺失或解析失败时回退本地默认配置
        val remoteRawText = NacosClient.tryGetConfig(dataId)
        val initialConfig = parseInitialConfig(dataId, remoteRawText, localRawText, serializer)
        configName2LatestConfigMap[name] = initialConfig

        // 3. 注册 Nacos 变更监听器：远端修改 <name>.yml 后自动重解析、刷新缓存并触发回调
        NacosClient.addConfigListener(dataId) { updatedRawText ->
            applyReload(name, dataId, updatedRawText, serializer, onReload)
        }

        return initialConfig
    }

    /*
     功能：手动触发指定配置的 YAML 热重载解析（同时供 Nacos 监听回调与单元测试复用）。
     */
    internal fun <T : Any> applyReload(
        name: String,
        dataId: String,
        updatedRawText: String,
        serializer: KSerializer<T>,
        onReload: ((T) -> Unit)?,
    ): T {
        val updatedConfig = yaml.decodeFromString(serializer, updatedRawText)
        configName2LatestConfigMap[name] = updatedConfig
        logger.info { "Nacos 配置热更新解析成功: dataId=$dataId" }
        if (onReload != null) {
            onReload(updatedConfig)
        }
        return updatedConfig
    }

    /*
     功能：获取指定配置名当前内存缓存中的最新配置对象（可感知 Nacos 热更新结果）。
     */
    @Suppress("UNCHECKED_CAST")
    fun <T : Any> getCached(name: String): T? {
        return configName2LatestConfigMap[name] as? T
    }

    /*
     功能：根据启动参数、Nacos/Net/Mongo 配置与环境变量组装最终的节点运行时配置。
     */
    fun buildRuntimeNodeConfig(
        launchArgs: NodeLaunchArgs,
        nacosConfig: NacosConfig,
        netConfig: NetConfig,
        mongoConfig: MongoConfig,
        envMap: Map<String, String> = System.getenv(),
    ): RuntimeNodeConfig {
        // 1. 校验节点编号合法性并解析节点内外网 IP 地址
        require(launchArgs.id >= 1) { "节点 id 必须 >= 1，当前值: ${launchArgs.id}" }
        val privateIp = netConfig.resolvePrivateIp(envMap)
        val publicIp = netConfig.resolvePublicIp(envMap)

        // 2. 按「命令行参数 > 环境变量 > net.yml 基准端口」计算各类监听端口
        val envHttpPort = envMap["CHAT_HTTP_PORT"]?.toIntOrNull()
        val envWsPort = envMap["CHAT_WS_PORT"]?.toIntOrNull()
        val envGrpcPort = envMap["CHAT_GRPC_PORT"]?.toIntOrNull()

        val httpPort = launchArgs.cliHttpPort ?: envHttpPort ?: netConfig.portalHttpPort(launchArgs.id, envMap)
        val wsPort = launchArgs.cliWsPort ?: envWsPort ?: netConfig.gameWsPort(launchArgs.id, envMap)
        val grpcPort = launchArgs.cliGrpcPort ?: envGrpcPort ?: netConfig.grpcPort(launchArgs.kind, launchArgs.id)

        // 3. 组装并返回最终节点运行时配置
        return RuntimeNodeConfig(
            kind = launchArgs.kind,
            id = launchArgs.id,
            privateIp = privateIp,
            publicIp = publicIp,
            httpPort = httpPort,
            wsPort = wsPort,
            grpcPort = grpcPort,
            wsPath = netConfig.wsPath,
            nacos = nacosConfig,
            mongo = mongoConfig,
        )
    }

    /*
     功能：优先解析 Nacos 远程 YAML 配置，失败或为空时回退解析本地 YAML 配置。
     */
    private fun <T : Any> parseInitialConfig(
        dataId: String,
        remoteRawText: String?,
        localRawText: String,
        serializer: KSerializer<T>,
    ): T {
        if (!remoteRawText.isNullOrBlank()) {
            try {
                val remoteConfig = yaml.decodeFromString(serializer, remoteRawText)
                logger.info { "从 Nacos 加载远程配置成功: dataId=$dataId" }
                return remoteConfig
            } catch (ex: Exception) {
                logger.warn(ex) { "解析 Nacos 远程配置失败，回退到本地配置: dataId=$dataId" }
            }
        }
        return yaml.decodeFromString(serializer, localRawText)
    }

    /*
     功能：按「显式目录 -> ../conf/<name>.yml -> conf/<name>.yml -> classpath conf/<name>.yml」读取本地配置文件全文。
     */
    private fun readLocalText(name: String, explicitConfDir: String?): String {
        val fileName = "$name$YAML_SUFFIX"

        // 1. 构造外部本地配置文件候选路径列表
        val candidateConfigFileList = mutableListOf<File>()
        if (!explicitConfDir.isNullOrBlank()) {
            candidateConfigFileList.add(File(explicitConfDir, fileName))
        }
        candidateConfigFileList.add(File("../$CONFIG_DIR_NAME/$fileName"))
        candidateConfigFileList.add(File("$CONFIG_DIR_NAME/$fileName"))

        // 2. 命中外部可读文件时优先直接读取
        for (configFile in candidateConfigFileList) {
            if (configFile.isFile && configFile.canRead()) {
                logger.info { "从外部本地文件加载配置: ${configFile.absolutePath}" }
                return configFile.readText(Charsets.UTF_8)
            }
        }

        // 3. 外部文件不存在时回退读取打包在 classpath 内的 conf/<name>.yml
        val resourcePath = "$CONFIG_DIR_NAME/$fileName"
        val resourceStream = ConfigLoader::class.java.classLoader.getResourceAsStream(resourcePath)
        if (resourceStream == null) {
            throw IllegalStateException("找不到内置配置文件: $resourcePath")
        }
        logger.info { "从 classpath 加载内置配置: $resourcePath" }
        return resourceStream.bufferedReader(Charsets.UTF_8).use { reader ->
            reader.readText()
        }
    }
}
