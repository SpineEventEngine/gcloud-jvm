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

import com.google.cloud.datastore.Key
import io.kotest.matchers.shouldBe
import io.spine.base.Identifier.newUuid
import io.spine.core.TenantId
import io.spine.core.tenantId
import io.spine.type.TypeUrl
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Supplements the Java-based [EntitiesTest] with the tests of the deprecated methods
 * accepting [TypeUrl].
 */
@DisplayName("`Entities` should")
@Suppress("DEPRECATION") // Tests the deprecated methods.
internal class EntitiesSpec {

    private val message = tenantId { value = newUuid() }
    private val key = Key.newBuilder("some-project", "some-kind", "some-name").build()
    private val entity = Entities.fromMessage(message, key)
    private val typeUrl = TypeUrl.of(TenantId::class.java)

    @Test
    fun `restore a message by its type URL`() {
        val restored: TenantId = Entities.toMessage(entity, typeUrl)

        restored shouldBe message
    }

    @Test
    fun `create a function restoring messages by their type URL`() {
        val toMessage = Entities.toMessage<TenantId>(typeUrl)

        toMessage.apply(entity) shouldBe message
    }
}
