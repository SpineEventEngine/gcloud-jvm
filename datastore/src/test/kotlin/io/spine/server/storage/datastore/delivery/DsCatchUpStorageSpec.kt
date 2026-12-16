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

import io.spine.server.delivery.CatchUpStorage
import io.spine.server.delivery.CatchUpStorageTest
import io.spine.testing.server.storage.datastore.EmulatorTest
import io.spine.testing.server.storage.datastore.TestDatastoreStorageFactory
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName

/**
 * Runs the tests of the storage of catch-up jobs on top of Datastore.
 */
@DisplayName("Datastore-backed `CatchUpStorage` should")
@EmulatorTest
internal class DsCatchUpStorageSpec : CatchUpStorageTest() {

    private val factory = TestDatastoreStorageFactory.local()

    override fun newStorage(): CatchUpStorage = factory.createCatchUpStorage(false)

    @AfterEach
    fun clearData() {
        factory.tearDown()
    }
}
