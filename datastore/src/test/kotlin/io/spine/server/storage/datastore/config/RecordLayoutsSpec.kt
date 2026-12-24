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

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.spine.core.BoundedContextNames.newName
import io.spine.core.Event
import io.spine.core.EventId
import io.spine.server.storage.StorageGroup
import io.spine.server.storage.datastore.Kind
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Tests the registration of the layouts for context-grouped storages,
 * such as the event store of a Bounded Context.
 */
@DisplayName("`RecordLayouts` should")
internal class RecordLayoutsSpec {

    @Test
    fun `serve the layout registered for a context-grouped storage`() {
        val custom = FlatLayout<EventId, Event>(Kind.of("BillingJournal"))
        val layouts = RecordLayouts.newBuilder()
            .add(newName("Billing"), Event::class.java, custom)
            .build()

        val group = StorageGroup.of(newName("Billing"))
        val found = layouts.find<EventId, Event>(Event::class.java, group)

        found shouldBeSameInstanceAs custom
    }

    @Test
    fun `default to a flat layout under the grouped kind for an unregistered context`() {
        val layouts = RecordLayouts.newBuilder().build()

        val group = StorageGroup.of(newName("Shipping"))
        val found = layouts.find<EventId, Event>(Event::class.java, group)

        found.shouldBeInstanceOf<FlatLayout<*, *>>()
        found.recordKind() shouldBe Kind.of(Event::class.java, group)
    }
}
