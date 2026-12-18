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

package io.spine.server.storage.datastore.query

import com.google.protobuf.timestamp
import com.google.protobuf.util.Durations
import com.google.protobuf.util.Timestamps
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.spine.base.Time.currentTime
import io.spine.query.RecordQuery
import io.spine.query.RecordQueryBuilder
import io.spine.server.ContextSpec
import io.spine.server.storage.given.GivenStorageProject.StgProjectColumns.due_date
import io.spine.server.storage.given.GivenStorageProject.newState
import io.spine.server.storage.given.StgProjectStorage
import io.spine.test.storage.StgProject
import io.spine.test.storage.StgProject.Status.CREATED
import io.spine.test.storage.StgProjectId
import io.spine.test.storage.stgProjectId
import io.spine.testing.server.storage.datastore.EmulatorTest
import io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Tests reading the records by a `Timestamp` column, when the time is more precise
 * than a microsecond.
 *
 * Datastore stores a `Timestamp` column precise only to the microsecond, while the record
 * keeps the exact time. A query without IDs runs as a Datastore query, so Datastore
 * filters it. A query that names the IDs of the records is filtered in memory
 * by [ColumnPredicate]. The same cases run for both kinds of queries, so that they
 * select the same records.
 */
@DisplayName("Reading records by a `Timestamp` column with sub-microsecond nanos should")
@EmulatorTest
internal class TimestampColumnSpec {

    private val factory = TestDatastoreStorageFactory.local()

    private val storage = StgProjectStorage(
        ContextSpec.singleTenant(TimestampColumnSpec::class.java.name),
        factory
    )

    /**
     * The time of the record, with nanos below the microsecond.
     */
    private val time = timestamp {
        seconds = currentTime().seconds
        nanos = 704_001_875
    }

    @AfterEach
    fun clearData() {
        storage.close()
        factory.tearDown()
    }

    /**
     * The cases common to both kinds of queries.
     *
     * @param byId
     *         whether the query names the ID of the record.
     */
    abstract inner class Cases(private val byId: Boolean) {

        @Test
        fun `match the record by the time of the record`() {
            assertFound { it.where(due_date).isEqualTo(time) }
        }

        @Test
        fun `match the record by a non-strict lower bound at its time`() {
            assertFound { it.where(due_date).isGreaterOrEqualTo(time) }
        }

        @Test
        fun `match the record by a non-strict upper bound at its time`() {
            assertFound { it.where(due_date).isLessOrEqualTo(time) }
        }

        @Test
        fun `not match the record by a strict lower bound at its time`() {
            assertNotFound { it.where(due_date).isGreaterThan(time) }
        }

        @Test
        fun `not match the record by a strict upper bound at its time`() {
            assertNotFound { it.where(due_date).isLessThan(time) }
        }

        @Test
        fun `compare the time to the microsecond`() {
            val earlierInSameMicrosecond = Timestamps.subtract(time, Durations.fromNanos(1))
            assertNotFound { it.where(due_date).isLessThan(earlierInSameMicrosecond) }
        }

        private fun assertFound(filter: ProjectFilter) {
            val (project, found) = writeAndRead(filter)
            found shouldContainExactly listOf(project)
        }

        private fun assertNotFound(filter: ProjectFilter) {
            val (_, found) = writeAndRead(filter)
            found.shouldBeEmpty()
        }

        private fun writeAndRead(filter: ProjectFilter): Pair<StgProject, List<StgProject>> {
            val projectId = stgProjectId { id = "project" }
            val project = newState(projectId, CREATED, time)
            storage.write(projectId, project)
            val all = RecordQuery.newBuilder(StgProjectId::class.java, StgProject::class.java)
            val builder = if (byId) all.id().`is`(projectId) else all
            val query = filter(builder).build()
            val found = storage.readAll(query).asSequence().toList()
            return project to found
        }
    }

    @Nested inner class
    `when read by a Datastore query` : Cases(byId = false)

    @Nested inner class
    `when read by IDs` : Cases(byId = true)
}

/**
 * Adds a filter to a query builder.
 */
private typealias ProjectFilter =
    (RecordQueryBuilder<StgProjectId, StgProject>) -> RecordQueryBuilder<StgProjectId, StgProject>
