package chat.common.mongo

import com.mongodb.MongoCommandException
import com.mongodb.MongoException
import com.mongodb.client.model.Filters
import com.mongodb.client.model.FindOneAndUpdateOptions
import com.mongodb.client.model.Indexes
import com.mongodb.client.model.Projections
import com.mongodb.client.model.ReplaceOptions
import com.mongodb.client.model.ReturnDocument
import com.mongodb.client.model.Updates
import com.mongodb.kotlin.client.coroutine.MongoCollection
import com.mongodb.kotlin.client.coroutine.MongoDatabase
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.toList
import org.bson.BsonDocument
import org.bson.conversions.Bson
import kotlin.reflect.KProperty1

/**
 * 泛型 MongoDB 协程集合封装（参考 SimpleKtActor DbCollection）。
 */
class DbCollection<Id : Any, Data : DbDocument<Id>>(
    private val mongoCollection: MongoCollection<Data>,
) {
    suspend fun findOne(id: Id): Data? {
        return mongoCollection.find(Filters.eq(FIELD_ID, id)).firstOrNull()
    }

    suspend fun findFirst(filter: Bson): Data? {
        return mongoCollection.find(filter).firstOrNull()
    }

    suspend fun findAll(): List<Data> {
        return mongoCollection.find().toList()
    }

    suspend fun findMany(filter: Bson): List<Data> {
        return mongoCollection.find(filter).toList()
    }

    suspend fun findSortedLimit(filter: Bson, sort: Bson, limit: Int): List<Data> {
        return mongoCollection.find(filter).sort(sort).limit(limit).toList()
    }

    suspend fun insert(data: Data): Boolean {
        try {
            mongoCollection.insertOne(data)
            return true
        } catch (ex: MongoException) {
            if (ex.code == ERR_DUPLICATE_KEY) {
                return false
            }
            throw ex
        }
    }

    suspend fun replace(data: Data): Boolean {
        val replaceResult = mongoCollection.replaceOne(
            Filters.eq(FIELD_ID, data._id),
            data,
            ReplaceOptions().upsert(true),
        )
        return replaceResult.wasAcknowledged()
    }

    suspend fun updateField(id: Id, field: KProperty1<Data, *>, value: Any?) {
        val update = if (value == null) {
            Updates.unset(field.name)
        } else {
            Updates.set(field.name, value)
        }
        mongoCollection.updateOne(Filters.eq(FIELD_ID, id), update)
    }

    suspend fun delete(id: Id): Boolean {
        val deleteResult = mongoCollection.deleteOne(Filters.eq(FIELD_ID, id))
        return deleteResult.deletedCount > 0L
    }

    /*
     功能：原子递增文档 Map 字段中指定强类型键对应的计数器，返回写入后的最新序号（对齐 SimpleKtActor DbCollection.inc）。
     */
    suspend fun <TK : Any> inc(id: Id, field: KProperty1<Data, Map<TK, Long>>, key: TK, value: Long = 1L): Long {
        // 1. 构造嵌套计数器字段路径及 upsert 返回更新后文档的查询选项
        val fieldName = "${field.name}.$key"
        val options = FindOneAndUpdateOptions()
            .upsert(true)
            .returnDocument(ReturnDocument.AFTER)
            .projection(Projections.include(fieldName))
        // 2. 执行原子 findOneAndUpdate 自增并解析返回最新序列值
        val updated = checkNotNull(
            mongoCollection.withDocumentClass<BsonDocument>().findOneAndUpdate(
                Filters.eq(FIELD_ID, id),
                Updates.inc(fieldName, value),
                options,
            ),
        )
        return updated.getDocument(field.name).getInt64(key.toString()).value
    }

    suspend fun createIndex(field: KProperty1<Data, *>) {
        mongoCollection.createIndex(Indexes.ascending(field.name))
    }

    suspend fun createIndex(indexKeys: Bson) {
        mongoCollection.createIndex(indexKeys)
    }

    companion object {
        // MongoDB 文档主键固定字段名
        const val FIELD_ID: String = "_id"
        // MongoDB 唯一键冲突错误码
        private const val ERR_DUPLICATE_KEY: Int = 11000
        // MongoDB 集合已存在错误码
        const val ERR_NAMESPACE_EXISTS: Int = 48

        suspend inline fun <Id : Any, reified Data : DbDocument<Id>> create(
            database: MongoDatabase,
            collectionName: String = Data::class.simpleName!!.removePrefix("Db"),
        ): DbCollection<Id, Data> {
            try {
                database.createCollection(collectionName)
            } catch (ex: MongoCommandException) {
                if (ex.errorCode != ERR_NAMESPACE_EXISTS) {
                    throw ex
                }
            }
            return DbCollection(database.getCollection<Data>(collectionName))
        }
    }
}
