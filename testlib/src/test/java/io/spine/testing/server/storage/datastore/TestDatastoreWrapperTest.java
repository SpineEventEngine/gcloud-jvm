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
import static io.spine.testing.server.storage.datastore.given.ATestDatastoreWrapper.wrap;
import static io.spine.testing.server.storage.datastore.given.AnEntity.withKeyCreatedBy;

@DisplayName("`TestDatastoreWrapper` should")
@EmulatorTest
class TestDatastoreWrapperTest {

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        new NullPointerTester()
                .testAllPublicStaticMethods(TestDatastoreWrapper.class);
    }

    @Test
    @DisplayName("wait for consistency if the parameter is specified on creation")
    void waitForConsistency() {
        var wrapper = wrap(TestDatastores.local(), true);
        var entity = withKeyCreatedBy(wrapper);
        wrapper.createOrUpdate(entity);

        assertThat(wrapper.waitedForConsistency()).isTrue();
    }

    @Test
    @DisplayName("ignore the wait for consistency if the parameter was set to `false`")
    void notWaitForConsistency() {
        var wrapper = wrap(TestDatastores.local(), false);
        var entity = withKeyCreatedBy(wrapper);
        wrapper.createOrUpdate(entity);

        assertThat(wrapper.waitedForConsistency()).isFalse();
    }

    @Test
    @DisplayName("drop all tables in the Datastore")
    void dropAllTables() {
        // Initialize the wrapper.
        var wrapper = TestDatastoreWrapper.wrap(TestDatastores.local(), false);

        // Create an entity.
        var entity = withKeyCreatedBy(wrapper);
        var key = entity.getKey();
        wrapper.createOrUpdate(entity);

        // Make sure the entity is read from the Datastore by key.
        var entityReadBeforeClear = wrapper.read(key);
        assertThat(entityReadBeforeClear).isPresent();

        // Drop all data.
        wrapper.dropAllTables();

        // Make sure the entity is no longer present in the Datastore.
        var entityReadAfterClear = wrapper.read(key);
        assertThat(entityReadAfterClear).isEmpty();
    }
}
