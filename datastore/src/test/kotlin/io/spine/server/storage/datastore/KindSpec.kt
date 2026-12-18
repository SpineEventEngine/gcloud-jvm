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

package io.spine.server.storage.datastore

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.spine.core.BoundedContextNames.newName
import io.spine.core.Event
import io.spine.server.storage.StorageGroup
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Supplements the Java-based [KindTest] with cases covering the composition
 * of kinds for grouped storages, including the event stores of Bounded Contexts.
 */
@DisplayName("`Kind`, when composing a grouped kind, should")
internal class KindSpec {

    @Test
    fun `compose a grouped kind from the group name and the record type`() {
        Kind.of(Event::class.java, StorageGroup("Billing")).value() shouldBe "Billing-Event"
    }

    @Test
    fun `compose the kind of a context event store from the context-derived group`() {
        val group = StorageGroup.of(newName("Billing"))

        Kind.of(Event::class.java, group).value() shouldBe "Billing-Event"
    }

    @Test
    fun `keep the group name verbatim, telling case-different names apart`() {
        val upper = Kind.of(Event::class.java, StorageGroup("Billing"))
        val lower = Kind.of(Event::class.java, StorageGroup("billing"))

        lower.value() shouldBe "billing-Event"
        lower shouldNotBe upper
    }
}
