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
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`FrameworkColumnMapping` should")
internal class FrameworkColumnMappingSpec {

    private val mapping = FrameworkColumnMapping()

    @Test
    fun `store 'Timestamp's as 'LongValue' nanoseconds`() {
        // The last three digits are below the microsecond.
        val nanos = 1_766_300_000_704_001_075L
        val time = Timestamps.fromNanos(nanos)
        mapping.of(Timestamp::class.java).applyTo(time) shouldBe LongValue.of(nanos)
    }

    @Test
    fun `fail on a 'Timestamp' out of the range of 'LongValue' nanoseconds`() {
        val rule = mapping.of(Timestamp::class.java)
        shouldThrow<ArithmeticException> {
            rule.applyTo(Timestamps.MAX_VALUE)
        }
    }

    @Test
    fun `store other types as the default mapping does`() {
        val version = Versions.newVersion(3, currentTime())
        mapping.of(Version::class.java).applyTo(version) shouldBe
                DsColumnMapping().of(Version::class.java).applyTo(version)
    }
}
