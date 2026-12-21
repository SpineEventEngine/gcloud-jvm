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

import com.google.cloud.Timestamp.ofTimeSecondsAndNanos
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
import io.spine.core.copy
import io.spine.grpc.MemoizingObserver
import io.spine.protobuf.AnyPacker
import io.spine.server.ContextSpec
import io.spine.server.delivery.CatchUp
import io.spine.server.delivery.ShardSessionRecord
import io.spine.server.delivery.catchUpId
import io.spine.server.delivery.shardIndex
import io.spine.server.delivery.shardSessionRecord
import io.spine.server.entity.EntityRecord
import io.spine.server.entity.entityRecord
import io.spine.server.entity.storage.EntityEventColumns
import io.spine.server.entity.storage.EntityStateHistoryColumns
import io.spine.server.event.EventStore
import io.spine.server.event.eventStreamQuery
import io.spine.server.storage.StorageGroup
import io.spine.server.storage.datastore.Kind
import io.spine.server.storage.datastore.delivery.DsSessionStorage
import io.spine.server.storage.datastore.delivery.SessionRecordColumn
import io.spine.server.storage.datastore.delivery.given.TimestampAsString
import io.spine.server.storage.datastore.given.DatastoreStorageFactoryTestEnv.StgProjectAggregate
import io.spine.server.storage.datastore.record.given.HistoryStorageTestEnv.context
import io.spine.server.storage.given.GivenStorageProject
import io.spine.server.storage.given.GivenStorageProject.StgProjectColumns
import io.spine.server.storage.given.StgProjectStorage
import io.spine.test.storage.StgProject
import io.spine.test.storage.event.StgProjectCreated
import io.spine.test.storage.stgProject
import io.spine.test.storage.stgProjectId
import io.spine.testdata.Sample
import io.spine.testing.server.TestEventFactory
import io.spine.testing.server.storage.datastore.EmulatorTest
import io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory
import io.spine.testing.server.storage.datastore.TestDatastores
import io.spine.type.TypeName
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import com.google.protobuf.Any as ProtoAny

/**
 * Tests that the records that the framework stores for its own needs keep their
 * `Timestamp`s as nanoseconds in `LongValue`s, whatever column mapping the application sets,
 * while the records of the application follow its mapping.
 *
 * Most tests use [TimestampAsString] for the mapping of the application. Neither
 * the default mapping nor the mapping of the framework records stores strings, so
 * the type of a stored value tells which mapping was applied.
 *
 * With the default mapping, the application's `Timestamp`s are Datastore date-time values.
 */
@DisplayName("`FrameworkRecords` should")
@EmulatorTest
internal class FrameworkRecordsIgTest {

    private val factory = TestDatastoreStorageFactory.local(TimestampAsString())

    @AfterEach
    fun clearData() {
        factory.tearDown()
    }

    @Nested
    @DisplayName("store `Timestamp`s as `LongValue` nanoseconds despite the custom mapping in")
    inner class StoreTimestampsAsLong {

        private val projectGroup = StorageGroup.of(StgProjectAggregate::class.java)

        @Test
        fun `the event store`() {
            val event = newEvent()
            factory.createEventStore(eventStoreContext).append(event)

            val kind = Kind.of(Event::class.java, StorageGroup.of(eventStoreContext.name()))
            storedValue(kind, CREATED) shouldBeNanosOf event.context.timestamp
        }

        @Test
        fun `the event history of entities`() {
            val event = newEvent()
            factory.createEntityEventStorage(context(), StgProjectAggregate::class.java)
                .write(event)

            val column = EntityEventColumns.created.name().value()
            storedValue(Kind.of(Event::class.java, projectGroup), column) shouldBeNanosOf
                    event.context.timestamp
        }

        @Test
        fun `the state history of entities`() {
            val record = stateRecord()
            factory.createEntityStateHistoryStorage(context(), StgProjectAggregate::class.java)
                .write(record)

            val column = EntityStateHistoryColumns.created.name().value()
            storedValue(Kind.of(EntityRecord::class.java, projectGroup), column) shouldBeNanosOf
                    record.version.timestamp
        }

        @Test
        fun `the catch-up processes`() {
            val whenLastRead = currentTime()
            val id = catchUpId {
                uuid = Identifier.newUuid()
                projectionType = TypeName.of(StgProject::class.java).value()
            }
            // Only the columns matter here, so the other required fields are left unset.
            val catchUp = CatchUp.newBuilder()
                .setId(id)
                .setWhenLastRead(whenLastRead)
                .buildPartial()
            factory.createCatchUpStorage(false)
                .write(id, recordOf(Identifier.pack(id), AnyPacker.pack(catchUp)))

            storedValue(Kind.of(CatchUp::class.java), WHEN_LAST_READ) shouldBeNanosOf whenLastRead
        }

        @Test
        fun `the sessions of the delivery shards`() {
            val whenLastPicked = currentTime()
            val session = shardSessionRecord {
                index = shardIndex {
                    index = 0
                    ofTotal = 1
                }
                this.whenLastPicked = whenLastPicked
            }
            DsSessionStorage(factory, context()).write(session)

            val column = SessionRecordColumn.when_last_picked.name().value()
            storedValue(Kind.of(ShardSessionRecord::class.java), column) shouldBeNanosOf
                    whenLastPicked
        }
    }

    @Test
    fun `apply the custom column mapping to the records of the application`() {
        val id = GivenStorageProject.newId()
        val project = GivenStorageProject.newState(id)
        StgProjectStorage(context(), factory).write(id, project)

        val stored = storedValue(
            Kind.of(StgProject::class.java),
            StgProjectColumns.due_date.name().value()
        )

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

        eventStore.read() shouldContainExactly events
        eventStore.read(after = events[0].context.timestamp) shouldContainExactly events.drop(1)
    }

    @Nested
    @DisplayName("with the default column mapping")
    inner class DefaultMapping {

        private val defaultFactory = TestDatastoreStorageFactory.local()

        @AfterEach
        fun clearDefaultFactory() {
            defaultFactory.tearDown()
        }

        @Test
        fun `store the 'Timestamp's of the framework records as 'LongValue' nanoseconds`() {
            val event = newEvent()
            defaultFactory.createEventStore(eventStoreContext).append(event)

            val kind = Kind.of(Event::class.java, StorageGroup.of(eventStoreContext.name()))
            storedValue(kind, CREATED) shouldBeNanosOf event.context.timestamp
        }

        @Test
        fun `store the 'Timestamp's of the application as Datastore date-time values`() {
            val id = GivenStorageProject.newId()
            val project = GivenStorageProject.newState(id)
            StgProjectStorage(context(), defaultFactory).write(id, project)

            val stored = storedValue(
                Kind.of(StgProject::class.java),
                StgProjectColumns.due_date.name().value()
            )

            val dueDate = project.dueDate
            stored.type shouldBe ValueType.TIMESTAMP
            stored.get() shouldBe ofTimeSecondsAndNanos(
                dueDate.seconds,
                dueDate.nanos - dueDate.nanos % NANOS_PER_MICROSECOND
            )
        }
    }

    private fun newEvent(at: Timestamp = currentTime()): Event {
        val event = eventFactory.createEvent(Sample.messageOfType(StgProjectCreated::class.java))
        return event.copy {
            context = context.copy { timestamp = at }
        }
    }

    private fun stateRecord(): EntityRecord {
        val projectId = stgProjectId { id = "framework-records-test" }
        return recordOf(Identifier.pack(projectId), AnyPacker.pack(stgProject { id = projectId }))
    }

    private fun recordOf(id: ProtoAny, state: ProtoAny): EntityRecord = entityRecord {
        entityId = id
        this.state = state
        version = Versions.newVersion(1, currentTime())
    }

    private companion object {

        /**
         * The name of the column with the time of creating an event in the event store.
         *
         * The column definitions of the event store are internal to the framework.
         */
        const val CREATED = "created"

        /**
         * The name of the column with the time of the last read of a catch-up process.
         */
        const val WHEN_LAST_READ = "when_last_read"

        const val NANOS_PER_MICROSECOND = 1_000

        val eventStoreContext: ContextSpec =
            ContextSpec.singleTenant(FrameworkRecordsIgTest::class.java.simpleName)

        val eventFactory: TestEventFactory = TestEventFactory.newInstance(
            Identifier.pack(stgProjectId { id = "event-producer" }),
            FrameworkRecordsIgTest::class.java
        )

        /**
         * Reads the value of the given property of the only stored entity of the given kind.
         */
        fun storedValue(kind: Kind, property: String): Value<*> {
            val query = Query.newEntityQueryBuilder()
                .setKind(kind.value())
                .build()
            return TestDatastores.local()
                .run(query)
                .asSequence()
                .single()
                .getValue(property)
        }

        infix fun Value<*>.shouldBeNanosOf(time: Timestamp) {
            type shouldBe ValueType.LONG
            get() shouldBe Timestamps.toNanos(time)
        }

        fun EventStore.read(after: Timestamp? = null): List<Event> {
            val query = eventStreamQuery {
                if (after != null) {
                    this.after = after
                }
            }
            val observer = MemoizingObserver<Event>()
            read(query, observer)
            return observer.responses()
        }
    }
}
