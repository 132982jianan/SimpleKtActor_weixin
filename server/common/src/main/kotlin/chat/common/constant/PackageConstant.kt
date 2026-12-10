package chat.common.constant

/*
 功能：各服务模块单例扫描包路径常量（对齐 SimpleKtActor PackageConstant），禁止在启动类中硬编码包路径字符串。
 */
object PackageConstant {
    // Common 公共模块单例生命周期组件扫描包
    const val COMMON_SERVICES: String = "chat.common"

    // Portal 入口服单例生命周期组件扫描包
    const val PORTAL_SERVICES: String = "chat.portal"

    // Game 接入服单例生命周期组件扫描包
    const val GAME_SERVICES: String = "chat.game"

    // Center 中心服单例生命周期组件扫描包
    const val CENTER_SERVICES: String = "chat.center"

    // Chat 房间服单例生命周期组件扫描包
    const val CHAT_SERVICES: String = "chat.server"
}
