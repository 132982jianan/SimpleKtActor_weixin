package chat.common.mongo

/**
 * 独立 MongoDB 文档主键契约（移植自 SimpleKtActor DbDocument）。
 */
interface DbDocument<Id : Any> {
    val _id: Id
}
