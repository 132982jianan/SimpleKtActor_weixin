package chat.common.modules.config.module

import chat.common.modules.config.model.IConfigModule
import chat.common.xls.GlobalConfig
import chat.common.xls.Tables

/**
 * 全局竖表配置模块（参考 SimpleKtActor GlobalConfigModule）：
 * 直接暴露 Luban 生成的 GlobalConfig，新增字段无需手写常量。
 */
object GlobalConfigModule : IConfigModule {
    @Volatile
    private var loaded: GlobalConfig? = null

    val global: GlobalConfig
        get() {
            val current = loaded
            if (current == null) {
                throw IllegalStateException("GlobalConfigModule 尚未初始化，请先调用 ConfigService.load()")
            }
            return current
        }

    override fun loadConfig(tables: Tables) {
        loaded = tables.tbGlobalConfig.data()
    }

    fun isLoaded(): Boolean {
        return loaded != null
    }
}
