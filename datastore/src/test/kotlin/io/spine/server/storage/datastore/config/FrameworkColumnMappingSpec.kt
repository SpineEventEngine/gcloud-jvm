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

import com.google.cloud.datastore.LongValue
import com.google.protobuf.Timestamp
import com.google.protobuf.util.Timestamps
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.spine.base.Time.currentTime
import io.spine.core.Version
import io.spine.core.Versions
import io.spine.server.delivery.CatchUp
import io.spine.server.delivery.CatchUpId
import io.spine.server.delivery.InboxMessage
import io.spine.server.delivery.InboxMessageId
import io.spine.server.delivery.ShardIndex
import io.spine.server.delivery.ShardSessionRecord
import io.spine.server.storage.RecordSpec
import io.spine.server.storage.datastore.record.given.HistoryStorageTestEnv.journalSpec
import io.spine.server.storage.datastore.record.given.HistoryStorageTestEnv.stateHistorySpec
import io.spine.server.storage.given.GivenStorageProject
import io.spine.testing.UtilityClassTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`FrameworkRecords` should")
internal class FrameworkRecordsSpec :
    UtilityClassTest<FrameworkRecords>(FrameworkRecords::class.java) {

    @Test
    fun `include the events`() {
        FrameworkRecords.includes(journalSpec()) shouldBe true
    }

    @Test
    fun `include the inbox messages`() {
        val spec = RecordSpec(
            InboxMessageId::class.java,
            InboxMessage::class.java,
            InboxMessage::getId
        )
        FrameworkRecords.includes(spec) shouldBe true
    }

    @Test
    fun `include the catch-up processes`() {
        val spec = RecordSpec(CatchUpId::class.java, CatchUp::class.java, CatchUp::getId)
        FrameworkRecords.includes(spec) shouldBe true
    }

    @Test
    fun `include the sessions of the delivery shards`() {
        val spec = RecordSpec(
            ShardIndex::class.java,
            ShardSessionRecord::class.java,
            ShardSessionRecord::getIndex
        )
        FrameworkRecords.includes(spec) shouldBe true
    }

    @Test
    fun `include the state history of entities by the type of its identifiers`() {
        FrameworkRecords.includes(stateHistorySpec()) shouldBe true
    }

    @Test
    fun `not include the records of the application`() {
        FrameworkRecords.includes(GivenStorageProject.messageSpec()) shouldBe false
    }

    @Nested
    @DisplayName("provide the column mapping which")
    inner class TheMapping {

        private val mapping = FrameworkRecords.columnMapping()

        @Test
        fun `stores 'Timestamp's as 'LongValue' nanoseconds`() {
            // The last three digits are below the microsecond.
            val nanos = 1_766_300_000_704_001_075L
            val time = Timestamps.fromNanos(nanos)
            mapping.of(Timestamp::class.java).applyTo(time) shouldBe LongValue.of(nanos)
        }

        @Test
        fun `fails on a 'Timestamp' out of the range of 'LongValue' nanoseconds`() {
            val rule = mapping.of(Timestamp::class.java)
            shouldThrow<ArithmeticException> {
                rule.applyTo(Timestamps.MAX_VALUE)
            }
        }

        @Test
        fun `stores other types as the default mapping does`() {
            val version = Versions.newVersion(3, currentTime())
            mapping.of(Version::class.java).applyTo(version) shouldBe
                    DsColumnMapping().of(Version::class.java).applyTo(version)
        }
    }
}
