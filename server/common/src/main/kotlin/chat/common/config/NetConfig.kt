package chat.common.config

import kotlinx.serialization.Serializable

/*
 功能：集群节点网络地址与端口基准配置（对应 conf/net.yml，对齐 SimpleKtActor NetConfig 端口自增规则：basePort + id - 1）。
 */
@Serializable
data class NetConfig(
    // 读取内网地址的环境变量名
    val privateIpEnv: String = "RPC_CONFIG_PRIVATE_IP",
    // 读取对外公网/宿主机地址的环境变量名
    val publicIpEnv: String = "RPC_CONFIG_PUBLIC_IP",
    // 读取对外端口偏移量的环境变量名
    val portOffsetEnv: String = "RPC_CONFIG_PORT_OFFSET",
    // Portal 入口服 HTTP 起始端口（portal1 = 8080）
    val portalHttpBasePort: Int = 8080,
    // Game 接入服 WebSocket 起始端口（game1~3 = 8081~8083）
    val gameWsBasePort: Int = 8081,
    // Game 接入服内部 gRPC 起始端口（game1~3 = 9101~9103）
    val gameGrpcBasePort: Int = 9101,
    // Center 中心服内部 gRPC 起始端口（center1 = 9201）
    val centerGrpcBasePort: Int = 9201,
    // Chat 房间服内部 gRPC 起始端口（chat1~3 = 9001~9003）
    val chatGrpcBasePort: Int = 9001,
    // Game 接入服 WebSocket 挂载路径
    val wsPath: String = "/ws",
) {
    /*
     功能：解析当前节点内网地址（优先读取环境变量，未设置时默认 127.0.0.1）。
     */
    fun resolvePrivateIp(envMap: Map<String, String> = System.getenv()): String {
        val envPrivateIp = envMap[privateIpEnv]
        if (!envPrivateIp.isNullOrBlank()) {
            return envPrivateIp
        }
        return "127.0.0.1"
    }

    /*
     功能：解析当前节点对外地址（优先读取环境变量，未设置时默认 127.0.0.1）。
     */
    fun resolvePublicIp(envMap: Map<String, String> = System.getenv()): String {
        val envPublicIp = envMap[publicIpEnv]
        if (!envPublicIp.isNullOrBlank()) {
            return envPublicIp
        }
        return "127.0.0.1"
    }

    /*
     功能：解析对外端口偏移量（未设置或非法时为 0）。
     */
    fun resolvePortOffset(envMap: Map<String, String> = System.getenv()): Int {
        return envMap[portOffsetEnv]?.toIntOrNull() ?: 0
    }

    /*
     功能：计算指定编号 Portal 节点的 HTTP 端口（portalHttpBasePort + portOffset + id - 1）。
     */
    fun portalHttpPort(id: Int, envMap: Map<String, String> = System.getenv()): Int {
        return portalHttpBasePort + resolvePortOffset(envMap) + id - 1
    }

    /*
     功能：计算指定编号 Game 节点的 WebSocket 端口（gameWsBasePort + portOffset + id - 1）。
     */
    fun gameWsPort(id: Int, envMap: Map<String, String> = System.getenv()): Int {
        return gameWsBasePort + resolvePortOffset(envMap) + id - 1
    }

    /*
     功能：计算指定类型与编号节点的内部 gRPC 端口（basePort + id - 1；Portal 无 gRPC 返回 0）。
     */
    fun grpcPort(kind: NodeKind, id: Int): Int {
        val basePort = when (kind) {
            NodeKind.portal -> return 0
            NodeKind.game -> gameGrpcBasePort
            NodeKind.center -> centerGrpcBasePort
            NodeKind.chat -> chatGrpcBasePort
        }
        return basePort + id - 1
    }
}
