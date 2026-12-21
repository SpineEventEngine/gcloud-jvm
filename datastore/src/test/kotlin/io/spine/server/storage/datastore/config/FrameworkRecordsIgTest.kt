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

package io.spine.server.storage.datastore.config

import com.google.cloud.datastore.Query
import com.google.cloud.datastore.Value
import com.google.cloud.datastore.ValueType
import com.google.protobuf.Timestamp
import com.google.protobuf.util.Durations
import com.google.protobuf.util.Timestamps
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.spine.base.Identifier
import io.spine.base.Time.currentTime
import io.spine.core.Event
import io.spine.core.Versions
import io.spine.grpc.MemoizingObserver
import io.spine.protobuf.AnyPacker
import io.spine.server.ContextSpec
import io.spine.server.delivery.CatchUp
import io.spine.server.delivery.CatchUpId
import io.spine.server.delivery.ShardIndex
import io.spine.server.delivery.ShardSessionRecord
import io.spine.server.entity.EntityRecord
import io.spine.server.entity.entityRecord
import io.spine.server.event.EventStore
import io.spine.server.event.EventStreamQuery
import io.spine.server.storage.datastore.delivery.DsSessionStorage
import io.spine.server.storage.datastore.delivery.given.TimestampAsString
import io.spine.server.storage.datastore.given.DatastoreStorageFactoryTestEnv.StgProjectAggregate
import io.spine.server.storage.datastore.record.given.HistoryStorageTestEnv.context
import io.spine.server.storage.given.GivenStorageProject
import io.spine.server.storage.given.StgProjectStorage
import io.spine.test.storage.event.StgProjectCreated
import io.spine.test.storage.stgProject
import io.spine.test.storage.stgProjectId
import io.spine.testdata.Sample
import io.spine.testing.server.TestEventFactory
import io.spine.testing.server.storage.datastore.EmulatorTest
import io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory
import io.spine.testing.server.storage.datastore.TestDatastores
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Tests that the records which the framework stores for its own needs keep their
 * `Timestamp`s as `int64` nanoseconds, while the application sets a column mapping
 * which stores `Timestamp`s as strings.
 *
 * The time of receiving an `InboxMessage` is covered by `InboxMessageFormatIgTest`.
 */
@DisplayName("`FrameworkRecords` should")
@EmulatorTest
internal class FrameworkRecordsIgTest {

    private val factory = TestDatastoreStorageFactory.local(TimestampAsString())
    private val entityId = stgProjectId { id = "framework-records-test" }

    @AfterEach
    fun clearData() {
        factory.tearDown()
    }

    @Nested
    @DisplayName("store `Timestamp`s as `int64` despite the custom column mapping in")
    inner class StoreTimestampsAsLong {

        @Test
        fun `the event store`() {
            val event = newEvent()
            factory.createEventStore(eventStoreContext).append(event)

            storedValue("created") shouldBeNanosOf event.context.timestamp
        }

        @Test
        fun `the event history of entities`() {
            val event = newEvent()
            factory.createEntityEventStorage(context(), StgProjectAggregate::class.java)
                .write(event)

            storedValue("created") shouldBeNanosOf event.context.timestamp
        }

        @Test
        fun `the state history of entities`() {
            val record = stateRecord()
            factory.createEntityStateHistoryStorage(context(), StgProjectAggregate::class.java)
                .write(record)

            storedValue("created") shouldBeNanosOf record.version.timestamp
        }

        @Test
        fun `the catch-up processes`() {
            val whenLastRead = currentTime()
            val id = CatchUpId.newBuilder()
                .setUuid(Identifier.newUuid())
                .setProjectionType("spine.test.storage.StgProject")
                .buildPartial()
            val catchUp = CatchUp.newBuilder()
                .setId(id)
                .setWhenLastRead(whenLastRead)
                .buildPartial()
            factory.createCatchUpStorage(false)
                .write(id, recordOf(Identifier.pack(id), AnyPacker.pack(catchUp)))

            storedValue("when_last_read") shouldBeNanosOf whenLastRead
        }

        @Test
        fun `the sessions of the delivery shards`() {
            val whenLastPicked = currentTime()
            val session = ShardSessionRecord.newBuilder()
                .setIndex(ShardIndex.newBuilder().setIndex(0).setOfTotal(1))
                .setWhenLastPicked(whenLastPicked)
                .build()
            DsSessionStorage(factory, context()).write(session)

            storedValue("when_last_picked") shouldBeNanosOf whenLastPicked
        }
    }

    @Test
    fun `apply the custom column mapping to the records of the application`() {
        val id = GivenStorageProject.newId()
        val project = GivenStorageProject.newState(id)
        StgProjectStorage(context(), factory).write(id, project)

        val stored = storedValue("due_date")

        stored.type shouldBe ValueType.STRING
        stored.get() shouldBe Timestamps.toString(project.dueDate)
    }

    @Test
    fun `read the events created within the same microsecond in their order`() {
        val start = Timestamps.fromSeconds(currentTime().seconds)
        val events = (0L..2L).map { newEvent(Timestamps.add(start, Durations.fromNanos(it))) }
        val eventStore = factory.createEventStore(eventStoreContext)
        // Store in the reversed order, so that it does not match the expected one.
        events.reversed().forEach(eventStore::append)

        eventStore.readAfter(null) shouldContainExactly events
        eventStore.readAfter(events[0].context.timestamp) shouldContainExactly events.drop(1)
    }

    private fun newEvent(at: Timestamp = currentTime()): Event {
        val event = eventFactory.createEvent(Sample.messageOfType(StgProjectCreated::class.java))
        return event.toBuilder()
            .apply { contextBuilder.timestamp = at }
            .build()
    }

    private fun stateRecord(): EntityRecord =
        recordOf(Identifier.pack(entityId), AnyPacker.pack(stgProject { id = entityId }))

    private fun recordOf(id: com.google.protobuf.Any, state: com.google.protobuf.Any) =
        entityRecord {
            entityId = id
            this.state = state
            version = Versions.newVersion(1, currentTime())
        }

    private companion object {

        val eventStoreContext: ContextSpec =
            ContextSpec.singleTenant(FrameworkRecordsIgTest::class.java.simpleName)

        val eventFactory: TestEventFactory = TestEventFactory.newInstance(
            Identifier.pack(stgProjectId { id = "event-producer" }),
            FrameworkRecordsIgTest::class.java
        )

        /**
         * Reads the value of the given property of the only stored entity which has it.
         */
        fun storedValue(property: String): Value<*> {
            val query = Query.newEntityQueryBuilder().build()
            return TestDatastores.local()
                .run(query)
                .asSequence()
                .single { it.contains(property) }
                .getValue(property)
        }

        infix fun Value<*>.shouldBeNanosOf(time: Timestamp) {
            type shouldBe ValueType.LONG
            get() shouldBe Timestamps.toNanos(time)
        }

        fun EventStore.readAfter(time: Timestamp?): List<Event> {
            val query = EventStreamQuery.newBuilder()
            time?.let { query.setAfter(it) }
            val observer = MemoizingObserver<Event>()
            read(query.build(), observer)
            return observer.responses()
        }
    }
}
