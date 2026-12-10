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
    private val modules: List<IConfigModule> = listOf(GlobalConfigModule),
) : IService {
    private val reloadMutex = Mutex()
    private lateinit var lubanTables: Tables

    suspend fun load() {
        reloadMutex.withLock {
            val tablesTmp = readTables()
            for (module in modules) {
                module.loadConfig(tablesTmp)
            }
            lubanTables = tablesTmp
            logger.info { "Luban 配置加载完成，配置模块数=${modules.size}" }
        }
    }

    fun loadSync() {
        val tablesTmp = Tables(jsonLoader)
        for (module in modules) {
            module.loadConfig(tablesTmp)
        }
        lubanTables = tablesTmp
        logger.info { "Luban 配置同步加载完成，配置模块数=${modules.size}" }
    }

    suspend fun reload() {
        reloadMutex.withLock {
            val tablesTmp = readTables()
            val updated = mutableListOf<IConfigModule>()
            try {
                for (module in modules) {
                    module.loadConfig(tablesTmp)
                    updated.add(module)
                }
            } catch (failure: Exception) {
                if (::lubanTables.isInitialized) {
                    for (module in updated) {
                        module.loadConfig(lubanTables)
                    }
                }
                throw failure
            }
            lubanTables = tablesTmp
            logger.info { "Luban 配置重载完成，配置模块数=${modules.size}" }
        }
    }

    private suspend fun readTables(): Tables = withContext(Dispatchers.IO) {
        Tables(jsonLoader)
    }

    companion object {
        private fun readTable(name: String): JsonElement {
            val path = "config/json/$name.json"
            val external = listOf(File("../$path"), File(path)).firstOrNull { it.isFile }
            val stream = external?.inputStream()
                ?: ConfigManager::class.java.classLoader.getResourceAsStream(path)
                ?: throw FileNotFoundException("找不到 Luban 导出配置文件 $path")
            return stream.bufferedReader(Charsets.UTF_8).use { JsonParser.parseReader(it) }
        }
    }
}
