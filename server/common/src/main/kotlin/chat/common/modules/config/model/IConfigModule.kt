package chat.common.modules.config.model

import chat.common.xls.Tables

/**
 * 领域配置模块接口（参考 SimpleKtActor IConfigModule）：
 * 从同一套 Luban Tables 加载本领域配置，保证热重载一致性。
 */
interface IConfigModule {
    fun loadConfig(tables: Tables)
}
