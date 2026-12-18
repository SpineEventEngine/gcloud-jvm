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

import com.google.common.base.Supplier;
import io.spine.annotation.Internal;
import io.spine.core.TenantId;
import io.spine.server.storage.datastore.DatastoreStorageFactory;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A supplier for the {@linkplain Namespace namespaces}, based on the current multitenancy
 * configuration and {@linkplain TenantId tenant ID}.
 */
@Internal
public abstract class NamespaceSupplier implements Supplier<Namespace> {

    /** Avoid direct initialization from outside the package. */
    NamespaceSupplier() {
    }

    /**
     * Creates a new {@code NamespaceSupplier} suitable for the single-tenant environment
     * with the default namespace value.
     *
     * @param defaultNamespace
     *         the default namespace
     * @return an instance of {@code NamespaceSupplier} configured for the single-tenant environment
     */
    public static NamespaceSupplier singleTenant(String defaultNamespace) {
        checkNotNull(defaultNamespace);
        return new SingleTenantNamespaceSupplier(defaultNamespace);
    }

    /**
     * Creates a new {@code NamespaceSupplier} suitable for the single-tenant environment
     * with an empty namespace value.
     *
     * @return an instance of {@code NamespaceSupplier} configured for the single-tenant environment
     */
    public static NamespaceSupplier singleTenant() {
        return new SingleTenantNamespaceSupplier(null);
    }

    /**
     * Creates a new {@code NamespaceSupplier} suitable for the multi-tenant environment.
     *
     * @param converterFactory
     *         the namespace converter to use
     * @return an instance of {@code NamespaceSupplier} configured for the multi-tenant environment
     */
    public static NamespaceSupplier multitenant(NamespaceConverterFactory converterFactory) {
        return MultitenantNamespaceSupplier.withConvertersBy(converterFactory);
    }

    /**
     * Generates a {@link Namespace} based on the current {@linkplain TenantId tenant ID}.
     *
     * @return an instance of {@link Namespace} representing either the current tenant ID or the
     *         default namespace if the {@linkplain DatastoreStorageFactory storage factory} passed
     *         upon the initialization is configured to be single tenant
     */
    @Override
    public abstract Namespace get();

    /**
     * Shown if this instance of {@code NamespaceSupplier} is multitenant or not.
     *
     * @return {@code true} if this supplier is multitenant, {@code false} otherwise
     */
    public abstract boolean isMultitenant();
}
