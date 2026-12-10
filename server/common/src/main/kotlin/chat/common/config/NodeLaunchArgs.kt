package chat.common.config

/*
 功能：服务端启动命令行参数载体，传递给各节点 Start 与 CommonStart 完成 Nacos 接入及分层配置加载。
 */
data class NodeLaunchArgs(
    // 当前进程节点类型（portal / game / center / chat）
    val kind: NodeKind,
    // 同类型节点编号（从 1 开始自增）
    val id: Int = 1,
    // 可选外部 conf 配置目录路径（--conf-dir）
    val confDir: String? = null,
    // 可选命令行显式覆盖的 Portal HTTP 端口
    val cliHttpPort: Int? = null,
    // 可选命令行显式覆盖的 Game WebSocket 端口
    val cliWsPort: Int? = null,
    // 可选命令行显式覆盖的内部 gRPC 端口
    val cliGrpcPort: Int? = null,
    // 可选命令行显式覆盖的 Nacos 地址（host:port）
    val cliNacosAddr: String? = null,
) {
    // 组合后的集群进程名称（例如 portal1、game2）
    val nodeName: String
        get() {
            return "${kind.name}$id"
        }
}
