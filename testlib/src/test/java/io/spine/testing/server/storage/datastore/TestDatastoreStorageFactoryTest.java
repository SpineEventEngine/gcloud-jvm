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

package io.spine.testing.server.storage.datastore;

import com.google.common.testing.NullPointerTester;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static io.spine.testing.server.storage.datastore.given.AnEntity.withKeyCreatedBy;

@DisplayName("`TestDatastoreStorageFactory` should")
@EmulatorTest
class TestDatastoreStorageFactoryTest {

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        new NullPointerTester()
                .testAllPublicStaticMethods(TestDatastoreStorageFactory.class);
    }

    @Test
    @DisplayName("wrap the specified Datastore with a `TestDatastoreWrapper`")
    void wrapDatastore() {
        var factory = TestDatastoreStorageFactory.local();
        var wrapper = factory.newDatastoreWrapper(false);
        assertThat(wrapper).isInstanceOf(TestDatastoreWrapper.class);
    }

    @Test
    @DisplayName("clear all data in the Datastore")
    void clearDatastore() {
        // Initialize the factory.
        var factory = TestDatastoreStorageFactory.local();
        var wrapper = factory.newDatastoreWrapper(false);

        // Create an entity.
        var entity = withKeyCreatedBy(wrapper);
        var key = entity.getKey();
        wrapper.createOrUpdate(entity);

        // Make sure the entity is read from the Datastore by key.
        var entityReadBeforeClear = wrapper.read(key);
        assertThat(entityReadBeforeClear).isPresent();

        // Clear the Datastore.
        factory.clear();

        // Make sure entity is no longer present.
        var entityReadAfterClear = wrapper.read(key);
        assertThat(entityReadAfterClear).isEmpty();
    }
}
