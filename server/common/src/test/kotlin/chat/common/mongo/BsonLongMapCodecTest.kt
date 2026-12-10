package chat.common.mongo

import chat.common.db.DbChatRoom
import chat.common.db.DbFriendEntry
import chat.common.db.DbFriendProfile
import com.mongodb.MongoClientSettings
import org.bson.BsonBinaryReader
import org.bson.BsonBinaryWriter
import org.bson.codecs.DecoderContext
import org.bson.codecs.EncoderContext
import org.bson.io.BasicOutputBuffer
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class BsonLongMapCodecTest {

    @Test
    fun `DbChatRoom with Long map keys and Set fields round trips via default Mongo codec registry`() {
        val original = DbChatRoom(
            _id = 1001L,
            roomName = "技术交流群",
            isLobby = false,
            creatorPlayerId = 10001L,
            creatorName = "alice",
            createdAt = 1700000000000L,
            notice = "欢迎加入",
            adminPlayerIdSet = linkedSetOf(10002L, 10003L),
            memberPlayerIdSet = linkedSetOf(10001L, 10002L, 10003L),
            playerId2MemberNameMap = linkedMapOf(
                10001L to "alice",
                10002L to "bob",
                10003L to "charlie",
            ),
        )

        val codec = MongoClientSettings.getDefaultCodecRegistry().get(DbChatRoom::class.java)
        val output = BasicOutputBuffer()
        BsonBinaryWriter(output).use { writer ->
            codec.encode(writer, original, EncoderContext.builder().build())
        }
        val decoded = BsonBinaryReader(ByteBuffer.wrap(output.toByteArray())).use { reader ->
            codec.decode(reader, DecoderContext.builder().build())
        }

        assertEquals(original, decoded)
    }

    @Test
    fun `DbFriendProfile with Long map keys round trips via default Mongo codec registry`() {
        val original = DbFriendProfile(
            _id = 10001L,
            username = "alice",
            groups = listOf("我的好友", "同事"),
            playerId2FriendEntryMap = linkedMapOf(
                10002L to DbFriendEntry(
                    friendPlayerId = 10002L,
                    friendUsername = "bob",
                    groupName = "同事",
                    addedAt = 1700000001000L,
                ),
            ),
        )

        val codec = MongoClientSettings.getDefaultCodecRegistry().get(DbFriendProfile::class.java)
        val output = BasicOutputBuffer()
        BsonBinaryWriter(output).use { writer ->
            codec.encode(writer, original, EncoderContext.builder().build())
        }
        val decoded = BsonBinaryReader(ByteBuffer.wrap(output.toByteArray())).use { reader ->
            codec.decode(reader, DecoderContext.builder().build())
        }

        assertEquals(original, decoded)
    }
}
