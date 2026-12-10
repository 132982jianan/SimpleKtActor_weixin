package chat.common.mongo

import chat.common.db.DbAccount
import chat.common.db.DbChatMessage
import chat.common.db.DbChatRoom
import chat.common.db.DbCounter
import chat.common.db.DbFriendProfile
import chat.common.db.DbMomentPost
import chat.common.db.DbPlayer
import com.mongodb.client.model.Indexes
import com.mongodb.kotlin.client.coroutine.MongoDatabase
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * 全局 MongoDB 集合统一注册入口（对齐 SimpleKtActor Db）。
 */
object Db {
    @Volatile
    var initialized: Boolean = false
        private set

    lateinit var dbCounter: DbCollection<String, DbCounter>
        private set
    lateinit var dbAccount: DbCollection<String, DbAccount>
        private set
    lateinit var dbPlayer: DbCollection<Long, DbPlayer>
        private set
    lateinit var dbChatRoom: DbCollection<Long, DbChatRoom>
        private set
    lateinit var dbChatMessage: DbCollection<Long, DbChatMessage>
        private set
    lateinit var dbFriendProfile: DbCollection<Long, DbFriendProfile>
        private set
    lateinit var dbMomentPost: DbCollection<Long, DbMomentPost>
        private set

    suspend fun start() {
        if (!Mongo.isEnabled()) {
            initialized = false
            return
        }
        start(Mongo.getDatabase())
    }

    suspend fun start(database: MongoDatabase) {
        dbCounter = DbCollection.create(database)
        dbAccount = DbCollection.create(database)
        dbPlayer = DbCollection.create(database)
        dbChatRoom = DbCollection.create(database)
        dbChatMessage = DbCollection.create(database)
        dbFriendProfile = DbCollection.create(database)
        dbMomentPost = DbCollection.create(database)

        dbAccount.createIndex(DbAccount::loginName)
        dbPlayer.createIndex(DbPlayer::accountId)
        dbPlayer.createIndex(DbPlayer::username)
        dbChatRoom.createIndex(DbChatRoom::roomName)
        dbChatMessage.createIndex(
            Indexes.compoundIndex(
                Indexes.ascending("conversationKey"),
                Indexes.descending("timestamp", "_id"),
            ),
        )
        dbChatMessage.createIndex(DbChatMessage::senderName)
        dbChatMessage.createIndex(DbChatMessage::targetUsername)
        dbFriendProfile.createIndex(DbFriendProfile::username)
        dbMomentPost.createIndex(Indexes.descending("createdAt", "_id"))
        dbMomentPost.createIndex(DbMomentPost::authorPlayerId)

        initialized = true
        logger.info {
            "MongoDB 集合与索引初始化完成: [Counter, Account, Player, ChatRoom, ChatMessage, FriendProfile, MomentPost]"
        }
    }

    fun reset() {
        initialized = false
    }
}
