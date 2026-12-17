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

package io.spine.server.storage.datastore.delivery

import com.google.cloud.datastore.BooleanValue
import com.google.cloud.datastore.LongValue
import com.google.cloud.datastore.StringValue
import com.google.cloud.datastore.Value
import com.google.protobuf.Timestamp
import com.google.protobuf.timestamp
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.spine.server.storage.ColumnTypeMapping
import io.spine.server.storage.datastore.config.DsColumnMapping
import io.spine.server.storage.datastore.delivery.given.TimestampAsString
import io.spine.server.storage.datastore.given.TestColumnMapping
import io.spine.server.storage.datastore.given.TestColumnMapping.STRING_MAPPING_RESULT
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`InboxColumnMapping` should")
internal class InboxColumnMappingSpec {

    private val time = timestamp {
        seconds = 1_797_500_000
        nanos = 123_456_789
    }
    private val timeInNanos = LongValue.of(1_797_500_000_123_456_789)

    @Test
    fun `convert 'Timestamp' to nanoseconds`() {
        val mapping = InboxColumnMapping(DsColumnMapping())

        mapping.of(Timestamp::class.java).applyTo(time) shouldBe timeInNanos
    }

    @Test
    fun `ignore the rule for 'Timestamp' set in the original mapping`() {
        val mapping = InboxColumnMapping(TimestampAsString())

        mapping.of(Timestamp::class.java).applyTo(time) shouldBe timeInNanos
    }

    @Test
    fun `use the original mapping for other types`() {
        val mapping = InboxColumnMapping(TestColumnMapping())

        mapping.of(String::class.java).applyTo("some value") shouldBe STRING_MAPPING_RESULT
        mapping.of(Boolean::class.java).applyTo(true) shouldBe BooleanValue.of(true)
    }

    @Test
    fun `use the original mapping for 'null'`() {
        val original = NullAsString()
        val mapping = InboxColumnMapping(original)

        mapping.ofNull() shouldBeSameInstanceAs original.ofNull()
    }
}

/** The mapping with a custom rule for `null`. */
private class NullAsString : DsColumnMapping() {

    private val rule = ColumnTypeMapping<Any, StringValue> { StringValue.of("null") }

    override fun ofNull(): ColumnTypeMapping<*, out Value<*>> = rule
}
