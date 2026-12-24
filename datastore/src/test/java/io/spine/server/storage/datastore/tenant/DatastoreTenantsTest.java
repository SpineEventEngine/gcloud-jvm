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

package io.spine.server.storage.datastore.tenant;

import io.spine.core.TenantId;
import io.spine.testing.UtilityClassTest;
import io.spine.testing.server.storage.datastore.EmulatorTest;
import io.spine.testing.server.storage.datastore.TestDatastores;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DisplayName("`DatastoreTenants` should")
@EmulatorTest
final class DatastoreTenantsTest extends UtilityClassTest<DatastoreTenants> {

    DatastoreTenantsTest() {
        super(DatastoreTenants.class);
    }

    @Test
    @DisplayName("create tenant index")
    void testCreateIndex() {
        var index =
                DatastoreTenants.index(TestDatastores.local(), NamespaceConverterFactory.defaults());
        assertNotNull(index);
        assertThat(index).isInstanceOf(NamespaceIndex.class);

        var customNamespace = "Vmy-namespace";
        var customId = TenantId.newBuilder()
                .setValue(customNamespace)
                .build();
        index.keep(customId);

        var ids = index.all();
        assertThat(ids).contains(customId);
    }
}
