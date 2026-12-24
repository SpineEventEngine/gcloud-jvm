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

import org.jspecify.annotations.Nullable;

import static com.google.common.base.Strings.isNullOrEmpty;

/**
 * A {@link NamespaceSupplier} for single-tenant storage factories.
 */
final class SingleTenantNamespaceSupplier extends NamespaceSupplier {

    private static final String DEFAULT_NAMESPACE = "";

    private final Namespace namespace;

    SingleTenantNamespaceSupplier(@Nullable String namespace) {
        super();
        this.namespace = isNullOrEmpty(namespace)
                         ? Namespace.of(DEFAULT_NAMESPACE)
                         : Namespace.of(namespace);
    }

    /**
     * Obtains {@link Namespace} representing the empty string.
     */
    @Override
    public Namespace get() {
        return namespace;
    }

    @Override
    public boolean isMultitenant() {
        return false;
    }
}
