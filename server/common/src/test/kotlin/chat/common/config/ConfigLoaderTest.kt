package chat.common.config

import chat.common.nacos.NodeId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ConfigLoaderTest {

    @Test
    fun `loadLocal loads built-in conf yml files and builds expected cluster ports`() {
        val nacosConfig = ConfigLoader.loadLocal<NacosConfig>("nacos")
        val mongoConfig = ConfigLoader.loadLocal<MongoConfig>("mongo")
        val netConfig = ConfigLoader.loadLocal<NetConfig>("net")

        assertEquals("nacos", nacosConfig.host)
        assertEquals(38848, nacosConfig.port)
        assertEquals("chatroom", mongoConfig.database)

        val portal1Config = ConfigLoader.buildRuntimeNodeConfig(
            kind = NodeKind.portal,
            nodeId = NodeId(1),
            nacosConfig = nacosConfig,
            netConfig = netConfig,
            mongoConfig = mongoConfig,
            envMap = emptyMap(),
        )
        assertEquals(8080, portal1Config.httpPort)
        assertEquals(0, portal1Config.grpcPort)

        val game2Config = ConfigLoader.buildRuntimeNodeConfig(
            kind = NodeKind.game,
            nodeId = NodeId(2),
            nacosConfig = nacosConfig,
            netConfig = netConfig,
            mongoConfig = mongoConfig,
            envMap = mapOf("RPC_CONFIG_PRIVATE_IP" to "game2", "RPC_CONFIG_PUBLIC_IP" to "127.0.0.1"),
        )
        assertEquals(8082, game2Config.wsPort)
        assertEquals(9102, game2Config.grpcPort)
        assertEquals("game2", game2Config.privateIp)

        val center1Config = ConfigLoader.buildRuntimeNodeConfig(
            kind = NodeKind.center,
            nodeId = NodeId(1),
            nacosConfig = nacosConfig,
            netConfig = netConfig,
            mongoConfig = mongoConfig,
            envMap = emptyMap(),
        )
        assertEquals(9201, center1Config.grpcPort)

        val chat3Config = ConfigLoader.buildRuntimeNodeConfig(
            kind = NodeKind.chat,
            nodeId = NodeId(3),
            nacosConfig = nacosConfig,
            netConfig = netConfig,
            mongoConfig = mongoConfig,
            envMap = emptyMap(),
        )
        assertEquals(9003, chat3Config.grpcPort)
    }

    @Test
    fun `applyReload updates cached config and triggers listener callback`() {
        var callbackConfig: MongoConfig? = null
        val updatedYaml = """
            uri: "mongodb://10.0.0.8:37017"
            database: "chatroom_hot_reload"
        """.trimIndent()

        ConfigLoader.applyReload(
            name = "mongo",
            dataId = "mongo.yml",
            updatedRawText = updatedYaml,
            serializer = MongoConfig.serializer(),
            onReload = { updated ->
                callbackConfig = updated
            },
        )

        val cachedConfig = ConfigLoader.getCached<MongoConfig>("mongo")
        assertNotNull(cachedConfig)
        assertEquals("mongodb://10.0.0.8:37017", cachedConfig.uri)
        assertEquals("chatroom_hot_reload", cachedConfig.database)
        assertEquals(cachedConfig, callbackConfig)
    }
}
