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

package io.spine.server.storage.datastore.given;

import io.spine.server.storage.datastore.tenant.NamespaceSupplier;
import io.spine.server.storage.datastore.tenant.NamespaceConverterFactory;

/**
 * Factory of {@code NamespaceSupplier}s to use in tests.
 */
public final class TestNamespaceSuppliers {

    private TestNamespaceSuppliers() {
    }

    /**
     * Creates a single-tenant {@code NamespaceSupplier}.
     */
    public static NamespaceSupplier singleTenant() {
        return NamespaceSupplier.singleTenant();
    }

    /**
     * Creates a multi-tenant {@code NamespaceSupplier}.
     */
    public static NamespaceSupplier multitenant() {
        return NamespaceSupplier.multitenant(NamespaceConverterFactory.defaults());
    }
}
