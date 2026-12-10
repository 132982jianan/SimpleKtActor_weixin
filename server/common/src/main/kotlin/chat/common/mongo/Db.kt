package chat.common.mongo

import chat.common.db.DbAccount
import chat.common.db.DbChatMessage
import chat.common.db.DbChatRoom
import chat.common.db.DbFriendProfile
import chat.common.db.DbGlobal
import chat.common.db.DbMomentPost
import chat.common.db.DbPlayer
import com.mongodb.client.model.Indexes
import com.mongodb.kotlin.client.coroutine.MongoDatabase
import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * 全局 MongoDB 集合统一注册入口（对齐 SimpleKtActor Db，未初始化直接抛异常）。
 */
object Db {
    lateinit var dbGlobal: DbCollection<Int, DbGlobal>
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
        start(Mongo.getDatabase())
    }

    suspend fun start(database: MongoDatabase) {
        initDbCollection(database)
        initDbIndex()
    }

    private suspend fun initDbCollection(database: MongoDatabase) {
        // 创建并绑定全量业务集合（Global/Account/Player/ChatRoom/ChatMessage/FriendProfile/MomentPost）
        dbGlobal = DbCollection.create(database)
        dbAccount = DbCollection.create(database)
        dbPlayer = DbCollection.create(database)
        dbChatRoom = DbCollection.create(database)
        dbChatMessage = DbCollection.create(database)
        dbFriendProfile = DbCollection.create(database)
        dbMomentPost = DbCollection.create(database)
    }

    private suspend fun initDbIndex() {
        // 为各集合创建查询与时间线排序所需的单字段及复合索引
        dbAccount.createIndex(DbAccount::loginName)
        dbPlayer.createIndex(DbPlayer::accountId)
        dbPlayer.createIndex(DbPlayer::username)
        dbChatRoom.createIndex(DbChatRoom::roomName)
        dbChatMessage.createIndex(
            Indexes.compoundIndex(
                Indexes.ascending(DbChatMessage::conversationKey.name),
                Indexes.descending(DbChatMessage::timestamp.name, DbChatMessage::_id.name),
            ),
        )
        dbChatMessage.createIndex(DbChatMessage::senderName)
        dbChatMessage.createIndex(DbChatMessage::targetUsername)
        dbFriendProfile.createIndex(DbFriendProfile::username)
        dbMomentPost.createIndex(Indexes.descending(DbMomentPost::createdAt.name, DbMomentPost::_id.name))
        dbMomentPost.createIndex(DbMomentPost::authorPlayerId)

        logger.info {
            "MongoDB 集合与索引初始化完成: [Global, Account, Player, ChatRoom, ChatMessage, FriendProfile, MomentPost]"
        }
    }

}
