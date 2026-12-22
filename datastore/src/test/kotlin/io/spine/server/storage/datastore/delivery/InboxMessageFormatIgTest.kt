/*
 * Copyright 2026 CodeMatters, Lda.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under
 * the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language governing permissions
 * and limitations under the License.
 */

package io.spine.server.storage.datastore.delivery

import com.google.cloud.datastore.Entity
import com.google.cloud.datastore.Query
import com.google.cloud.datastore.Value
import com.google.cloud.datastore.ValueType
import com.google.protobuf.Timestamp
import com.google.protobuf.util.Durations
import com.google.protobuf.util.Timestamps
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.spine.base.Time.currentTime
import io.spine.server.delivery.InboxColumn
import io.spine.server.delivery.InboxMessage
import io.spine.server.delivery.given.TestInboxMessages.toDeliver
import io.spine.server.storage.datastore.DatastoreStorageFactory
import io.spine.server.storage.datastore.Kind
import io.spine.server.storage.datastore.delivery.given.TimestampAsString
import io.spine.test.storage.StgProject
import io.spine.testing.server.storage.datastore.EmulatorTest
import io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory
import io.spine.testing.server.storage.datastore.TestDatastores
import io.spine.type.TypeName
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Tests how the time of receiving an [InboxMessage] is stored in Datastore, and how the messages
 * are queried by this time.
 */
@DisplayName("`DatastoreStorageFactory`, when storing `InboxMessage`s, should")
@EmulatorTest
internal class InboxMessageFormatIgTest {

    private val factory = TestDatastoreStorageFactory.local()
    private val customized = TestDatastoreStorageFactory.local(TimestampAsString())

    @AfterEach
    fun clearData() {
        factory.tearDown()
        customized.tearDown()
    }

    @Test
    fun `store the time of receiving as 'LongValue' nanoseconds`() {
        assertStoresTimeAsLong(factory)
    }

    @Test
    fun `store the time of receiving as 'LongValue' nanoseconds despite a custom mapping`() {
        assertStoresTimeAsLong(customized)
    }

    @Test
    fun `tell apart the messages received within the same microsecond`() {
        assertQueriesByNanos(factory)
    }

    @Test
    fun `tell apart such messages if a custom column mapping is set`() {
        assertQueriesByNanos(customized)
    }

    /**
     * Checks that the values in the queries have the same format as the stored ones.
     */
    private fun assertQueriesByNanos(factory: DatastoreStorageFactory) {
        val start = Timestamps.fromSeconds(currentTime().seconds)
        val messages = (0L..2L).map { messageAt(Timestamps.add(start, nanos(it))) }
        val inbox = factory.createInboxStorage(false)
        // Write in the reversed order, so that it does not match the expected one.
        messages.reversed().forEach { inbox.write(it.id, it) }

        val shard = messages.first().id.index

        inbox.readAll(shard, null, pageSize) shouldContainExactly messages
        inbox.readAll(shard, messages[0].whenReceived, pageSize) shouldContainExactly
                messages.drop(1)
        inbox.newestMessageToDeliver(shard).get() shouldBe messages.last()
    }

    private fun assertStoresTimeAsLong(factory: DatastoreStorageFactory) {
        val message = messageAt(currentTime())
        factory.createInboxStorage(false)
            .write(message.id, message)

        val column = InboxColumn.received_at.name().value()
        val stored = readEntity().getValue<Value<*>>(column)

        stored.type shouldBe ValueType.LONG
        stored.get() shouldBe Timestamps.toNanos(message.whenReceived)
    }

    /** Reads the only stored message as a Datastore entity. */
    private fun readEntity(): Entity {
        val kind = Kind.of(InboxMessage::class.java).value()
        val query = Query.newEntityQueryBuilder().setKind(kind).build()
        return TestDatastores.local().run(query).asSequence().single()
    }

    private fun messageAt(time: Timestamp): InboxMessage =
        toDeliver("some-target", TypeName.of(StgProject::class.java), time)

    private fun nanos(value: Long) = Durations.fromNanos(value)

    private companion object {
        const val pageSize = 10
    }
}
