package chat.common.mongo

import kotlin.test.Test
import kotlin.test.assertFailsWith

class MongoFailFastTest {

    @Test
    fun `getDatabase throws IllegalStateException when Mongo is not initialized`() {
        Mongo.close()
        assertFailsWith<IllegalStateException> {
            Mongo.getDatabase()
        }
    }
}
