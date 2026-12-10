package chat.common.modules.config.manager

import chat.common.modules.config.model.IConfigModule
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.service.IService
import chat.common.xls.Tables
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException

private val logger = KotlinLogging.logger {}

/**
 * Luban 配置管理器（参考 SimpleKtActor ConfigManager，实现 IService 接入 SingletonFactory）。
 */
class ConfigManager(
    private val jsonLoader: Tables.IJsonLoader = Tables.IJsonLoader(::readTable),
    private val configModuleList: List<IConfigModule> = listOf(GlobalConfigModule),
) : IService {
    private val reloadMutex = Mutex()
    private lateinit var lubanTables: Tables

    suspend fun load() {
        reloadMutex.withLock {
            // 1. 在 IO 线程加载并解析全部 Luban JSON 配置表
            val tablesTmp = readTables()
            // 2. 依次通知各配置模块加载配置并更新当前表快照
            for (module in configModuleList) {
                module.loadConfig(tablesTmp)
            }
            lubanTables = tablesTmp
            logger.info { "Luban 配置加载完成，配置模块数=${configModuleList.size}" }
        }
    }

    fun loadSync() {
        val tablesTmp = Tables(jsonLoader)
        for (module in configModuleList) {
            module.loadConfig(tablesTmp)
        }
        lubanTables = tablesTmp
        logger.info { "Luban 配置同步加载完成，配置模块数=${configModuleList.size}" }
    }

    suspend fun reload() {
        reloadMutex.withLock {
            // 1. 重新读取最新的 Luban 配置表
            val tablesTmp = readTables()
            val updated = mutableListOf<IConfigModule>()
            // 2. 依次热重载各配置模块，并记录已完成更新的模块列表
            try {
                for (module in configModuleList) {
                    module.loadConfig(tablesTmp)
                    updated.add(module)
                }
            } catch (failure: Exception) {
                // 3. 若中途任一模块重载失败，使用旧快照回滚已更新模块并抛出异常
                if (::lubanTables.isInitialized) {
                    for (module in updated) {
                        module.loadConfig(lubanTables)
                    }
                }
                throw failure
            }
            // 4. 全部模块重载成功后提交新配置快照
            lubanTables = tablesTmp
            logger.info { "Luban 配置重载完成，配置模块数=${configModuleList.size}" }
        }
    }

    private suspend fun readTables(): Tables {
        return withContext(Dispatchers.IO) {
            Tables(jsonLoader)
        }
    }

    companion object {
        private fun readTable(name: String): JsonElement {
            // 1. 优先从外部配置目录查找 JSON 文件，缺失时回退到 classpath 资源
            val path = "config/json/$name.json"
            val external = listOf(File("../$path"), File(path)).firstOrNull { it.isFile }
            val stream = if (external != null) {
                external.inputStream()
            } else {
                ConfigManager::class.java.classLoader.getResourceAsStream(path)
            }
            // 2. 校验资源流存在性并以 UTF-8 解析为 JsonElement
            if (stream == null) {
                throw FileNotFoundException("找不到 Luban 导出配置文件 $path")
            }
            return stream.bufferedReader(Charsets.UTF_8).use { JsonParser.parseReader(it) }
        }
    }
}
