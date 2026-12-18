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

package io.spine.server.storage.datastore.record.given

import io.spine.core.Event
import io.spine.core.EventId
import io.spine.server.ContextSpec
import io.spine.server.entity.EntityRecord
import io.spine.server.entity.EntityStateKey
import io.spine.server.entity.entityStateKey
import io.spine.server.entity.storage.EntityEventColumns
import io.spine.server.entity.storage.EntityStateHistoryColumns
import io.spine.server.storage.RecordSpec
import io.spine.test.storage.StgProject

/**
 * The test environment for the specifications covering the storages
 * grouped by a [StorageGroup][io.spine.server.storage.StorageGroup].
 */
internal object HistoryStorageTestEnv {

    /**
     * Creates the specification of a single-tenant Bounded Context named after this class.
     */
    fun context(): ContextSpec = ContextSpec.singleTenant(HistoryStorageTestEnv::class.java.name)

    /**
     * Composes a record specification equal to the one used by
     * the [EntityEventStorage][io.spine.server.entity.storage.EntityEventStorage] journal.
     *
     * The framework composes the journal specification privately. The tests re-create it
     * to observe the kinds the factory allocates to grouped storages, expecting
     * the equally composed specifications to resolve to the same kinds.
     */
    fun journalSpec(): RecordSpec<EventId, Event> = RecordSpec(
        Event::class.java,
        EventId::class.java,
        Event::class.java,
        EntityEventColumns.definitions()
    ) { event -> event.id }

    /**
     * Composes a record specification equal to the one used by the
     * [EntityStateHistoryStorage][io.spine.server.entity.storage.EntityStateHistoryStorage]
     * of an entity with the [StgProject] state.
     *
     * See [journalSpec] on why the tests re-create the framework-private specification.
     */
    fun stateHistorySpec(): RecordSpec<EntityStateKey, EntityRecord> =
        RecordSpec(
            StgProject::class.java,
            EntityStateKey::class.java,
            EntityRecord::class.java,
            EntityStateHistoryColumns.definitions()
        ) { record ->
            entityStateKey {
                entityId = record.entityId
                version = record.version.number
            }
        }
}
