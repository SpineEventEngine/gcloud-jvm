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

import io.spine.annotation.Internal;
import io.spine.core.TenantId;

import static com.google.common.base.Preconditions.checkState;

/**
 * A default implementation of {@link NamespaceConverter}.
 */
@Internal
final class DefaultNamespaceConverter extends NamespaceConverter {

    private final boolean multitenant;

    /**
     * Creates an instance of {@code DefaultNamespaceConverter} with the passed multi-tenancy
     * setting.
     *
     * @param multitenant
     *         whether this converter is configured to work in multi-tenant environment
     */
    DefaultNamespaceConverter(boolean multitenant) {
        super();
        this.multitenant = multitenant;
    }

    private static NamespaceConverter forTenant(TenantId id) {
        var converterType = Namespace.ConverterType.forTenantId(id);
        return converterType.converter();
    }

    @Override
    protected String toString(TenantId tenantId) {
        return forTenant(tenantId).toString(tenantId);
    }

    @Override
    protected TenantId toTenantId(String namespace) {
        Namespace.ConverterType converterType;
        if (!multitenant) {
            converterType = Namespace.ConverterType.SINGLE_CUSTOM;
        } else {
            var typePrefix = String.valueOf(namespace.charAt(0));
            converterType = Namespace.typeOfPrefix(typePrefix);
            checkState(converterType != null,
                       "Could not determine a `TenantId` converter for namespace %s.",
                       namespace);
        }
        return converterType.converter().toTenantId(namespace);
    }
}
