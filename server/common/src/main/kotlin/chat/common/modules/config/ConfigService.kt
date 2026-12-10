package chat.common.modules.config

import chat.common.modules.config.manager.ConfigManager
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.service.EServiceOrder
import chat.common.service.IService
import chat.common.service.SingletonFactory

/**
 * 策划配置加载与热重载入口（对齐 SimpleKtActor ConfigService，通过 SingletonFactory 注入 ConfigManager）。
 */
object ConfigService : IService {
    private val configManager: ConfigManager
        get() = SingletonFactory.getInst(ConfigManager::class.java)

    override fun getOrder(): Int {
        return EServiceOrder.CONFIG_SERVICE.ordinal
    }

    override suspend fun onAfterInit() {
        load()
    }

    suspend fun load() {
        configManager.load()
    }

    fun ensureLoaded() {
        if (!GlobalConfigModule.isLoaded()) {
            ConfigManager().loadSync()
        }
    }

    suspend fun reload() {
        configManager.reload()
    }
}
