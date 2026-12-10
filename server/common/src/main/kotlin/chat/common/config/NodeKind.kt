package chat.common.config

/**
 * 节点类型枚举（对应统一入口的 --kind 参数：portal / game / center / chat）。
 */
enum class NodeKind {
    portal,
    game,
    center,
    chat,
}
