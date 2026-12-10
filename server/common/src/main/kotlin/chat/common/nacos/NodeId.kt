package chat.common.nacos

@JvmInline
value class NodeId(val id: Int) : Comparable<NodeId> {
    init {
        require(id > 0) { "NodeId 必须大于 0: $id" }
    }

    override fun compareTo(other: NodeId): Int {
        return id.compareTo(other.id)
    }

    override fun toString(): String {
        return id.toString()
    }
}
