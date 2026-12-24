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
import io.spine.server.storage.datastore.tenant.NamespaceConverters.PrefixedNamespaceToTenantIdConverter;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A {@link NamespaceConverterFactory} which creates converters which work with prefixed namespaces.
 *
 * <p>Users may want to supply custom namespaces for multitenant systems. In such case,
 * the resulting namespace which contains the data is composed of the given namespace (prefix) and
 * the tenant ID string representation. The two parts are separated with a {@code .} (dot) symbol.
 */
@Internal
public final class PrefixedNamespaceConverterFactory implements NamespaceConverterFactory {

    private static final String SEPARATOR = ".";

    private final String namespacePrefix;
    private final NamespaceConverterFactory delegate;

    public PrefixedNamespaceConverterFactory(String namespacePrefix, NamespaceConverterFactory delegate) {
        this.namespacePrefix = checkNotNull(namespacePrefix);
        this.delegate = checkNotNull(delegate);
    }

    @Override
    public NamespaceConverter get(boolean multitenant) {
        var converter = delegate.get(multitenant);
        return new Converter(namespacePrefix, converter);
    }

    /**
     * A {@link NamespaceConverter} which processes the namespace prefix and delegates
     * the significant part of a namespace to another converter.
     */
    private static final class Converter extends PrefixedNamespaceToTenantIdConverter {

        private final NamespaceConverter delegate;

        private Converter(String prefix, NamespaceConverter delegate) {
            super(prefix);
            this.delegate = checkNotNull(delegate);
        }

        @Override
        TenantId significantStringToTenantId(String namespace) {
            return namespace.startsWith(SEPARATOR)
                   ? delegate.convert(namespace.substring(SEPARATOR.length()))
                   : NOT_A_TENANT;
        }

        @Override
        String toSignificantString(TenantId tenantId) {
            return SEPARATOR + delegate.reverse().convert(tenantId);
        }
    }
}
