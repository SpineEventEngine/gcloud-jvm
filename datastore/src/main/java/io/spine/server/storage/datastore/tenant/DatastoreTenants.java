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

import com.google.cloud.datastore.Datastore;
import io.spine.server.tenant.TenantIndex;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A factory of the Datastore-specific Tenant related objects.
 */
public final class DatastoreTenants {

    /**
     * Prevents the utility class instantiation.
     */
    private DatastoreTenants() {
    }

    /**
     * Creates a {@link TenantIndex} for the given {@link Datastore}.
     *
     * <p>The index is shared by all multi-tenant Bounded Contexts of an application. Pass it
     * to the builder of the {@link io.spine.server.Application Application}.
     *
     * <p>An example of creating an application with the tenant index built on top of Datastore:
     * <pre>
     * {@code
     *     Datastore datastore = myDatastoreOptions.getService();
     *
     *     // Build the `ServerEnvironment` with the factory on top of the Datastore instance.
     *     // ...
     *
     *     // Build the `TenantIndex` on top of the same Datastore instance.
     *     TenantIndex myTenantIndex =
     *             DatastoreTenants.index(datastore, NamespaceConverterFactory.defaults());
     *
     *     Application application = Application.newBuilder()
     *             .setServerEnvironment(environment)
     *             .setTenantIndex(myTenantIndex)
     *             .add(BoundedContext.multiTenant("Code samples"))
     *             .build();
     * }
     * </pre>
     *
     * <p>An application that has only single-tenant contexts does not need
     * a {@code TenantIndex}, so this method assumes a multi-tenant application.
     *
     * @param datastore
     *         the {@link Datastore} to get the {@link TenantIndex} for
     * @return a new instance of the {@link TenantIndex}
     * @see io.spine.server.storage.datastore.DatastoreStorageFactory#configureTenantIndex(io.spine.server.Application.Builder)
     *         for an alternative method, suitable if you already have an instance of
     *         {@code DatastoreStorageFactory}
     */
    public static TenantIndex index(Datastore datastore, NamespaceConverterFactory converterFactory) {
        checkNotNull(datastore);
        checkNotNull(converterFactory);
        // We assume we are in a multi-tenant execution environment
        TenantIndex index = new NamespaceIndex(datastore, true, converterFactory);
        return index;
    }
}
