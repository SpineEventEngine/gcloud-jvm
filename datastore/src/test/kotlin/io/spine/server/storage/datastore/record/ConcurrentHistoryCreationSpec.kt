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
import io.spine.base.Identifier
import io.spine.base.Time.currentTime
import io.spine.core.Versions
import io.spine.protobuf.AnyPacker
import io.spine.server.entity.entityRecord
import io.spine.server.storage.datastore.DatastoreStorageFactory
import io.spine.server.storage.datastore.given.DatastoreStorageFactoryTestEnv.CollegeProjection
import io.spine.server.storage.datastore.given.DatastoreStorageFactoryTestEnv.StgProjectAggregate
import io.spine.server.storage.datastore.record.given.HistoryStorageTestEnv.context
import io.spine.test.storage.stgProject
import io.spine.test.storage.stgProjectId
import io.spine.testing.server.storage.datastore.EmulatorTest
import io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Tests that [DatastoreStorageFactory] tolerates the concurrent creation
 * of the storages sharing a Bounded Context.
 *
 * The framework may create a state history storage lazily — upon the first dispatch
 * to a recording repository, on a delivery worker thread — concurrently with
 * the storage creation of other repositories.
 * See the API note of `StorageFactory.createEntityStateHistoryStorage`.
 */
@DisplayName("`DatastoreStorageFactory`, on concurrent storage creation, should")
@EmulatorTest
internal class ConcurrentHistoryCreationSpec {

    private val factory = TestDatastoreStorageFactory.local()

    @AfterEach
    fun clearData() {
        factory.tearDown()
    }

    @Test
    fun `create each storage successfully, converging on one kind per storage group`() {
        val context = context()
        val threads = 8
        val started = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(threads)
        try {
            val creations = (1..threads).map { index ->
                executor.submit<Any> {
                    started.await()
                    if (index % 2 == 0) {
                        factory.createEntityStateHistoryStorage(
                            context, StgProjectAggregate::class.java
                        )
                    } else {
                        factory.createEntityEventStorage(context, CollegeProjection::class.java)
                    }
                }
            }
            started.countDown()

            // Each creation either succeeds or the test fails with the thrown cause.
            creations.forEach { it.get(30, TimeUnit.SECONDS) }
        } finally {
            executor.shutdownNow()
        }

        // The concurrently created storages converge on one physical kind:
        // a record written through a fresh storage instance is visible to another.
        val entityId = stgProjectId { id = "concurrently-tracked" }
        val record = entityRecord {
            this.entityId = Identifier.pack(entityId)
            state = AnyPacker.pack(stgProject { id = entityId })
            version = Versions.newVersion(1, currentTime())
        }
        val writer = factory.createEntityStateHistoryStorage(context, StgProjectAggregate::class.java)
        val reader = factory.createEntityStateHistoryStorage(context, StgProjectAggregate::class.java)
        writer.write(record)
        reader.historyBackward(entityId, batchSize = 1)
            .asSequence()
            .toList() shouldContainExactly listOf(record)
        reader.stateAt(entityId, currentTime()) shouldBe record
    }
}
