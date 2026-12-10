package chat.common.mongo

import com.mongodb.MongoCommandException
import com.mongodb.MongoException
import com.mongodb.client.model.Filters
import com.mongodb.client.model.FindOneAndUpdateOptions
import com.mongodb.client.model.Indexes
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
    suspend fun findOne(id: Id): Data? =
        mongoCollection.find(Filters.eq("_id", id)).firstOrNull()

    suspend fun findFirst(filter: Bson): Data? =
        mongoCollection.find(filter).firstOrNull()

    suspend fun findAll(): List<Data> =
        mongoCollection.find().toList()

    suspend fun findMany(filter: Bson): List<Data> =
        mongoCollection.find(filter).toList()

    suspend fun findSortedLimit(filter: Bson, sort: Bson, limit: Int): List<Data> =
        mongoCollection.find(filter).sort(sort).limit(limit).toList()

    suspend fun insert(data: Data): Boolean =
        try {
            mongoCollection.insertOne(data)
            true
        } catch (ex: MongoException) {
            if (ex.code == 11000) false else throw ex
        }

    suspend fun replace(data: Data): Boolean {
        val result = mongoCollection.replaceOne(
            Filters.eq("_id", data._id),
            data,
            ReplaceOptions().upsert(true),
        )
        return result.wasAcknowledged()
    }

    suspend fun updateField(id: Id, field: KProperty1<Data, *>, value: Any?) {
        val update = if (value == null) Updates.unset(field.name) else Updates.set(field.name, value)
        mongoCollection.updateOne(Filters.eq("_id", id), update)
    }

    suspend fun delete(id: Id): Boolean {
        val result = mongoCollection.deleteOne(Filters.eq("_id", id))
        return result.deletedCount > 0L
    }

    suspend fun incrementCounter(id: Id, fieldName: String, delta: Long = 1L): Long {
        val options = FindOneAndUpdateOptions()
            .upsert(true)
            .returnDocument(ReturnDocument.AFTER)
        val updated = checkNotNull(
            mongoCollection.withDocumentClass<BsonDocument>().findOneAndUpdate(
                Filters.eq("_id", id),
                Updates.inc(fieldName, delta),
                options,
            ),
        )
        return updated.getInt64(fieldName).value
    }

    suspend fun createIndex(field: KProperty1<Data, *>) {
        mongoCollection.createIndex(Indexes.ascending(field.name))
    }

    suspend fun createIndex(indexKeys: Bson) {
        mongoCollection.createIndex(indexKeys)
    }

    companion object {
        suspend inline fun <Id : Any, reified Data : DbDocument<Id>> create(
            database: MongoDatabase,
            collectionName: String = Data::class.simpleName!!.removePrefix("Db"),
        ): DbCollection<Id, Data> {
            try {
                database.createCollection(collectionName)
            } catch (ex: MongoCommandException) {
                if (ex.errorCode != 48) {
                    throw ex
                }
            }
            return DbCollection(database.getCollection<Data>(collectionName))
        }
    }
}
