package chat.common.nacos

import chat.common.config.NodeKind
import chat.common.config.RuntimeNodeConfig
import com.alibaba.nacos.api.naming.pojo.Instance

/**
 * 注册到 Nacos 的进程级节点元数据信息（对齐 SimpleKtActor NodeInfo 设计）。
 */
data class NodeInfo(
    val kind: NodeKind,
    val nodeId: NodeId,
    val privateIp: String,
    val privateRpcPort: Int,
    val publicIp: String,
    val publicWsPort: Int,
    val publicHttpPort: Int,
    val startInstant: Long,
    val processName: String,
) {
    fun toNacosInstance(): Instance {
        val instance = Instance()
        instance.ip = privateIp
        instance.port = when (kind) {
            NodeKind.chat -> privateRpcPort
            NodeKind.center -> privateRpcPort
            NodeKind.game -> privateRpcPort
            NodeKind.portal -> publicHttpPort
        }
        instance.isEphemeral = true
        instance.isHealthy = true
        instance.isEnabled = true
        instance.weight = 1.0
        instance.metadata = mutableMapOf(
            "kind" to kind.name,
            "nodeId" to nodeId.id.toString(),
            "privateIp" to privateIp,
            "privateRpcPort" to privateRpcPort.toString(),
            "publicIp" to publicIp,
            "publicWsPort" to publicWsPort.toString(),
            "publicHttpPort" to publicHttpPort.toString(),
            "startInstant" to startInstant.toString(),
            "processName" to processName,
        )
        return instance
    }

    companion object {
        fun fromRuntimeConfig(config: RuntimeNodeConfig): NodeInfo {
            val privateRpcPort = if (config.kind == NodeKind.portal) {
                0
            } else {
                config.grpcPort
            }
            val publicWsPort = if (config.kind == NodeKind.game) {
                config.wsPort
            } else {
                0
            }
            val publicHttpPort = if (config.kind == NodeKind.portal) {
                config.httpPort
            } else {
                0
            }
            return NodeInfo(
                kind = config.kind,
                nodeId = NodeId(config.id),
                privateIp = config.privateIp,
                privateRpcPort = privateRpcPort,
                publicIp = config.publicIp,
                publicWsPort = publicWsPort,
                publicHttpPort = publicHttpPort,
                startInstant = System.currentTimeMillis(),
                processName = config.nodeName,
            )
        }

        fun fromNacosInstance(kind: NodeKind, instance: Instance): NodeInfo? {
            // 1. 校验实例元数据与必填的 nodeId 字段
            val meta = instance.metadata
            if (meta == null) {
                return null
            }
            val nodeIdInt = meta["nodeId"]?.toIntOrNull()
            if (nodeIdInt == null) {
                return null
            }
            // 2. 解析内外网地址、端口、启动时间戳与进程名并构造 NodeInfo
            val privateIp = meta["privateIp"] ?: instance.ip
            val privateRpcPort = meta["privateRpcPort"]?.toIntOrNull() ?: 0
            val publicIp = meta["publicIp"] ?: privateIp
            val publicWsPort = meta["publicWsPort"]?.toIntOrNull() ?: 0
            val publicHttpPort = meta["publicHttpPort"]?.toIntOrNull() ?: 0
            val startInstant = meta["startInstant"]?.toLongOrNull() ?: 0L
            val processName = meta["processName"] ?: "${kind.name}$nodeIdInt"
            return NodeInfo(
                kind = kind,
                nodeId = NodeId(nodeIdInt),
                privateIp = privateIp,
                privateRpcPort = privateRpcPort,
                publicIp = publicIp,
                publicWsPort = publicWsPort,
                publicHttpPort = publicHttpPort,
                startInstant = startInstant,
                processName = processName,
            )
        }
    }
}
