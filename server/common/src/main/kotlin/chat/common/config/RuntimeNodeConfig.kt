package chat.common.config

/*
 功能：合并「命令行参数 > 环境变量 > Nacos 远程配置 > 本地 conf/<name>.yml」后的节点运行时配置。
 */
data class RuntimeNodeConfig(
    // 节点类型（portal / game / center / chat）
    val kind: NodeKind,
    // 同类型节点编号（从 1 开始）
    val id: Int,
    // 节点集群内网通信 IP 或容器主机名
    val privateIp: String,
    // 节点对外暴露 IP（供客户端直连）
    val publicIp: String,
    // Portal HTTP 监听端口
    val httpPort: Int,
    // Game WebSocket 监听端口
    val wsPort: Int,
    // 节点间 gRPC 监听端口
    val grpcPort: Int,
    // Game WebSocket 挂载路径
    val wsPath: String = "/ws",
    // Nacos 连接配置
    val nacos: NacosConfig = NacosConfig(),
    // MongoDB 连接配置
    val mongo: MongoConfig = MongoConfig(),
) {
    // 组合后的集群进程名称（例如 portal1、game1）
    val nodeName: String
        get() {
            return "${kind.name}$id"
        }
}
