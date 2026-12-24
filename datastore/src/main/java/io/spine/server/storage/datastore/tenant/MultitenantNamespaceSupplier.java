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
import io.spine.server.tenant.TenantFunction;

import org.jspecify.annotations.Nullable;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.util.Objects.requireNonNull;

/**
 * A {@link NamespaceSupplier} for multitenant storage factories.
 */
final class MultitenantNamespaceSupplier extends NamespaceSupplier {

    private final NamespaceConverterFactory converterFactory;

    static NamespaceSupplier withConvertersBy(NamespaceConverterFactory converterFactory) {
        return new MultitenantNamespaceSupplier(converterFactory);
    }

    private MultitenantNamespaceSupplier(NamespaceConverterFactory converterFactory) {
        super();
        this.converterFactory = checkNotNull(converterFactory);
    }

    /**
     * Obtains a namespace for the current tenant {@link TenantId ID}.
     *
     * @return the {@code Namespace} value
     */
    @Override
    public Namespace get() {
        var retriever = new TenantIdRetriever();
        var tenantId = retriever.execute();
        requireNonNull(tenantId);
        var result = Namespace.of(tenantId, true, converterFactory);
        return result;
    }

    @Override
    public boolean isMultitenant() {
        return true;
    }

    /**
     * A function disclosing the current tenant {@linkplain TenantId ID}.
     */
    private static class TenantIdRetriever extends TenantFunction<TenantId> {

        /**
         * Creates a new instance of {@code TenantIdRetriever}.
         *
         * @throws IllegalStateException
         *         if the application has a single tenant
         */
        private TenantIdRetriever() throws IllegalStateException {
            super(true);
        }

        /**
         * Retrieves the passed {@link TenantId}, ensuring it's not equal to {@code null}.
         *
         * @param input
         *         current {@link TenantId}
         * @return the input
         */
        @Override
        public TenantId apply(@Nullable TenantId input) {
            checkNotNull(input);
            return input;
        }
    }
}
