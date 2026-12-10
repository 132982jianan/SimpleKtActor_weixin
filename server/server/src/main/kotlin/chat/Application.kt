package chat

import chat.center.CenterStart
import chat.common.config.ConfigLoader
import chat.common.config.NodeKind
import chat.common.lifecycle.IServerStart
import chat.game.GameStart
import chat.portal.PortalStart
import chat.server.ChatStart
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.cli.ArgParser
import kotlinx.cli.ArgType
import kotlinx.cli.default
import kotlinx.cli.required
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runBlocking
import kotlin.system.exitProcess

/**
 * 分布式聊天室服务端统一启动入口（参考 SimpleKtActor ApplicationKt）：
 * 支持 --kind=portal|game|center|chat --id=1 等 GNU 风格参数，内置 JVM 优雅停机钩子。
 */
fun main(args: Array<String>) {
    runBlocking {
        // 1. 定义并解析 GNU 风格命令行参数（节点类型、编号、配置文件与端口/Nacos 覆盖项）
        val parser = ArgParser("chatroom-server")
        parser.prefixStyle = ArgParser.OptionPrefixStyle.GNU

        val kind by parser.option(
            ArgType.Choice<NodeKind>(),
            fullName = "kind",
            description = "节点类型（portal / game / center / chat）",
        ).required()
        val idArg by parser.option(
            ArgType.Int,
            fullName = "id",
            description = "同类型节点编号（从 1 开始自增）",
        ).default(1)
        val configArg by parser.option(
            ArgType.String,
            fullName = "config",
            description = "外部 YAML 配置文件路径",
        )
        val httpPortArg by parser.option(
            ArgType.Int,
            fullName = "http-port",
            description = "显式覆盖 Portal HTTP 端口",
        )
        val wsPortArg by parser.option(
            ArgType.Int,
            fullName = "ws-port",
            description = "显式覆盖 Game WebSocket 端口",
        )
        val grpcPortArg by parser.option(
            ArgType.Int,
            fullName = "grpc-port",
            description = "显式覆盖 gRPC 端口",
        )
        val nacosAddrArg by parser.option(
            ArgType.String,
            fullName = "nacos-addr",
            description = "显式覆盖 Nacos 地址（host:port）",
        )

        parser.parse(args)

        // 2. 初始化默认日志文件名并合并加载运行时节点配置
        val processName = "${kind.name}$idArg"
        if (System.getProperty("logFile").isNullOrBlank()) {
            System.setProperty("logFile", processName)
        }

        val logger = KotlinLogging.logger {}
        val runtimeConfig = ConfigLoader.load(
            kind = kind,
            id = idArg,
            configPath = configArg,
            cliHttpPort = httpPortArg,
            cliWsPort = wsPortArg,
            cliGrpcPort = grpcPortArg,
            cliNacosAddr = nacosAddrArg,
        )

        // 3. 按节点角色路由至对应的启动实现类
        val starter: IServerStart = when (kind) {
            NodeKind.portal -> PortalStart
            NodeKind.game -> GameStart
            NodeKind.center -> CenterStart
            NodeKind.chat -> ChatStart
        }

        // 4. 注册 JVM 优雅停机钩子，确保进程退出前有序释放网络、Actor 与外部连接资源
        val shutdownSignal = CompletableDeferred<Unit>()
        Runtime.getRuntime().addShutdownHook(
            Thread({
                logger.info { "收到停机信号，开始优雅关闭节点: process=$processName" }
                runBlocking {
                    try {
                        starter.stop()
                    } catch (ex: Throwable) {
                        if (ex is CancellationException) {
                            ensureActive()
                        }
                        logger.error(ex) { "节点关闭过程发生异常: process=$processName" }
                    }
                }
                shutdownSignal.complete(Unit)
            }, "shutdown-hook"),
        )

        // 5. 启动目标节点并阻塞等待停机信号，启动失败时以非零退出码终止进程
        try {
            starter.start(runtimeConfig)
            logger.info {
                "\n\n============================================================\n" +
                    "================ $processName 启动成功!!! ================\n" +
                    "============================================================\n"
            }
            shutdownSignal.await()
        } catch (ex: Throwable) {
            logger.error(ex) { "节点启动失败: process=$processName" }
            exitProcess(1)
        }
    }
}
