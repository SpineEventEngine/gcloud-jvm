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
import io.spine.server.delivery.CatchUp
import io.spine.server.delivery.CatchUpId
import io.spine.server.delivery.InboxMessage
import io.spine.server.delivery.InboxMessageId
import io.spine.server.storage.RecordSpec
import io.spine.server.storage.datastore.record.given.HistoryStorageTestEnv.journalSpec
import io.spine.server.storage.datastore.record.given.HistoryStorageTestEnv.stateHistorySpec
import io.spine.server.storage.given.GivenStorageProject
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`FrameworkRecords` should")
internal class FrameworkRecordsSpec {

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
    fun `include the state history of entities by the type of its identifiers`() {
        FrameworkRecords.includes(stateHistorySpec()) shouldBe true
    }

    @Test
    fun `not include the records of the application`() {
        FrameworkRecords.includes(GivenStorageProject.messageSpec()) shouldBe false
    }

    @Test
    fun `provide the default column mapping`() {
        FrameworkRecords.columnMapping().javaClass shouldBe DsColumnMapping::class.java
    }
}
