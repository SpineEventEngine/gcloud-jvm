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

package io.spine.server.storage.datastore.record

import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.base.Identifier
import io.spine.base.Identifier.newUuid
import io.spine.core.BoundedContextNames.newName
import io.spine.core.Event
import io.spine.core.EventId
import io.spine.grpc.StreamObservers.memoizingObserver
import io.spine.server.ContextSpec
import io.spine.server.event.EventStore
import io.spine.server.event.EventStreamQuery
import io.spine.server.storage.RecordSpec
import io.spine.server.storage.StorageGroup
import io.spine.server.storage.datastore.DatastoreStorageFactory
import io.spine.server.storage.datastore.Kind
import io.spine.server.storage.datastore.config.FlatLayout
import io.spine.test.storage.event.StgProjectCreated
import io.spine.test.storage.stgProjectId
import io.spine.testdata.Sample
import io.spine.testing.server.TestEventFactory
import io.spine.testing.server.storage.datastore.EmulatorTest
import io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory
import io.spine.testing.server.storage.datastore.TestDatastores
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Tests that the event stores of distinct Bounded Contexts served by one
 * [DatastoreStorageFactory][io.spine.server.storage.datastore.DatastoreStorageFactory]
 * land in distinct Datastore kinds.
 *
 * Since `core-jvm` groups the storage of an event store by the Bounded Context,
 * the storages of the two contexts below arrive at the factory with distinct
 * groups, and each `read` observes only the events appended to its own context.
 */
@DisplayName("`DatastoreStorageFactory`, when serving distinct Bounded Contexts, should")
@EmulatorTest
internal class EventLogIsolationSpec {

    private val factory = TestDatastoreStorageFactory.local()

    /**
     * A factory with a customized layout, created by the tests that need one.
     */
    private var customized: TestDatastoreStorageFactory? = null

    @AfterEach
    fun clearData() {
        factory.tearDown()
        customized?.tearDown()
        customized = null
    }

    @Test
    fun `store the events of each context under its own kind`() {
        val billing = factory.createEventStore(ContextSpec.singleTenant("Billing"))
        val shipping = factory.createEventStore(ContextSpec.singleTenant("Shipping"))

        val billingEvent = newEvent()
        val shippingEvent = newEvent()
        billing.append(billingEvent)
        shipping.append(shippingEvent)

        idsOf(billing) shouldContainExactly listOf(billingEvent.id)
        idsOf(shipping) shouldContainExactly listOf(shippingEvent.id)
    }

    /**
     * Verifies the effect of the context-addressed layout registration —
     * the scenario shown in the Javadoc of
     * [DatastoreStorageFactory.Builder.organizeRecords] and in the migration guide.
     */
    @Test
    fun `honor the custom kind registered for the event store of a context`() {
        val customized = TestDatastoreStorageFactory.basedOn(
            DatastoreStorageFactory.newBuilderWithDefaults(TestDatastores.local())
                .organizeRecords(
                    newName("Billing"),
                    Event::class.java,
                    FlatLayout<EventId, Event>(Kind.of("BillingJournal"))
                )
        )
        this.customized = customized

        val billing = customized.createEventStore(ContextSpec.singleTenant("Billing"))
        val shipping = customized.createEventStore(ContextSpec.singleTenant("Shipping"))

        // The event store of `Billing` takes the registered kind, while the store
        // of the context with no registration keeps the derived one.
        customized.kindOfEventStore("Billing") shouldBe "BillingJournal"
        customized.kindOfEventStore("Shipping") shouldBe "Shipping-Event"

        val billingEvent = newEvent()
        billing.append(billingEvent)
        shipping.append(newEvent())

        idsOf(billing) shouldContainExactly listOf(billingEvent.id)
    }

    /**
     * Returns the name of the kind backing the event store of the named context.
     */
    private fun DatastoreStorageFactory.kindOfEventStore(context: String): String {
        val group = StorageGroup.of(newName(context))
        val storage = createRecordStorage(
            ContextSpec.singleTenant(context), eventSpec(), group
        )
        return storage.shouldBeInstanceOf<DsRecordStorage<*, *>>()
            .kind()
            .value()
    }

    /**
     * Composes a record specification equal in identity to the one the event
     * store uses: `Event` records under `EventId` identifiers.
     */
    private fun eventSpec(): RecordSpec<EventId, Event> =
        RecordSpec(EventId::class.java, Event::class.java) { event ->
            requireNotNull(event.id)
        }

    /**
     * Pins the storage-level case-sensitivity of Datastore kinds.
     *
     * The migration guidance relies on kinds being stored verbatim: the
     * contexts differing only in case keep separate event logs. This is
     * the opposite of the RDBMS behavior, where such names denote one
     * table and the factory rejects them.
     */
    @Test
    fun `store the events of case-different contexts under distinct kinds`() {
        val upper = factory.createEventStore(ContextSpec.singleTenant("Billing"))
        val lower = factory.createEventStore(ContextSpec.singleTenant("billing"))

        val upperEvent = newEvent()
        val lowerEvent = newEvent()
        upper.append(upperEvent)
        lower.append(lowerEvent)

        idsOf(upper) shouldContainExactly listOf(upperEvent.id)
        idsOf(lower) shouldContainExactly listOf(lowerEvent.id)
    }

    /**
     * Reads the identifiers of all events stored in the given store.
     */
    private fun idsOf(store: EventStore): List<EventId> {
        val observer = memoizingObserver<Event>()
        store.read(EventStreamQuery.getDefaultInstance(), observer)
        return observer.responses().map { it.id }
    }

    private fun newEvent(): Event {
        val producer = stgProjectId {
            id = newUuid()
        }
        val eventFactory = TestEventFactory.newInstance(
            Identifier.pack(producer),
            EventLogIsolationSpec::class.java
        )
        return eventFactory.createEvent(Sample.messageOfType(StgProjectCreated::class.java))
    }
}
