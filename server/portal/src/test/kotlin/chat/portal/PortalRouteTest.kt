package chat.portal

import chat.common.config.NodeKind
import chat.common.http.KtorHttpServer
import chat.common.nacos.NacosServiceDiscovery
import chat.common.nacos.NodeId
import chat.common.nacos.NodeInfo
import chat.common.service.ServiceLifecycle
import chat.common.service.SingletonFactory
import chat.portal.modules.game.GameRouteService
import kotlinx.coroutines.runBlocking
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.URI
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PortalRouteTest {

    @AfterTest
    fun tearDown() {
        runBlocking {
            NacosServiceDiscovery.clearForTest()
            ServiceLifecycle.shutdown()
        }
    }

    @Test
    fun `portal allocates 3 game nodes round robin once center and chat are healthy`() {
        runBlocking {
            ServiceLifecycle.init("chat.common", "chat.portal")
            ServiceLifecycle.start()

            val routeService = SingletonFactory.getInst(GameRouteService::class.java)

            // Center 或 Chat 未就绪时返回空地址
            NacosServiceDiscovery.overrideNodesForTest(NodeKind.center, emptyList())
            NacosServiceDiscovery.overrideNodesForTest(NodeKind.chat, emptyList())
            NacosServiceDiscovery.overrideNodesForTest(
                NodeKind.game,
                listOf(
                    NodeInfo(NodeKind.game, NodeId(1), "127.0.0.1", 9101, "127.0.0.1", 8081, 0, 1L, "game1"),
                ),
            )
            assertNull(routeService.selectGameAddress().ip)

            // center1 + chat1~3 + game1~3 全部在线 -> 轮询分配
            NacosServiceDiscovery.overrideNodesForTest(
                NodeKind.center,
                listOf(NodeInfo(NodeKind.center, NodeId(1), "127.0.0.1", 9201, "127.0.0.1", 0, 0, 1L, "center1")),
            )
            NacosServiceDiscovery.overrideNodesForTest(
                NodeKind.chat,
                listOf(
                    NodeInfo(NodeKind.chat, NodeId(1), "127.0.0.1", 9001, "127.0.0.1", 0, 0, 1L, "chat1"),
                    NodeInfo(NodeKind.chat, NodeId(2), "127.0.0.1", 9002, "127.0.0.1", 0, 0, 1L, "chat2"),
                    NodeInfo(NodeKind.chat, NodeId(3), "127.0.0.1", 9003, "127.0.0.1", 0, 0, 1L, "chat3"),
                ),
            )
            NacosServiceDiscovery.overrideNodesForTest(
                NodeKind.game,
                listOf(
                    NodeInfo(NodeKind.game, NodeId(1), "127.0.0.1", 9101, "127.0.0.1", 8081, 0, 1L, "game1"),
                    NodeInfo(NodeKind.game, NodeId(2), "127.0.0.1", 9102, "127.0.0.1", 8082, 0, 1L, "game2"),
                    NodeInfo(NodeKind.game, NodeId(3), "127.0.0.1", 9103, "127.0.0.1", 8083, 0, 1L, "game3"),
                ),
            )

            val port = ServerSocket(0).use { it.localPort }
            val server = KtorHttpServer(port)
            server.start()
            try {
                val first = httpGet("http://127.0.0.1:$port/game")
                val second = httpGet("http://127.0.0.1:$port/game")
                val third = httpGet("http://127.0.0.1:$port/game")
                val games = httpGet("http://127.0.0.1:$port/games")
                val health = httpGet("http://127.0.0.1:$port/health")

                assertTrue(first.contains("\"processName\":\"game1\""))
                assertTrue(second.contains("\"processName\":\"game2\""))
                assertTrue(third.contains("\"processName\":\"game3\""))
                assertTrue(games.contains("\"ready\":true"))
                assertTrue(health.contains("\"status\":\"ok\""))
                assertTrue(health.contains("\"gameCount\":3"))
                assertTrue(health.contains("\"centerCount\":1"))
                assertTrue(health.contains("\"chatCount\":3"))
            } finally {
                server.stop()
            }
        }
    }

    private fun httpGet(url: String): String {
        val conn = URI(url).toURL().openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        assertEquals(200, conn.responseCode)
        return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
}
