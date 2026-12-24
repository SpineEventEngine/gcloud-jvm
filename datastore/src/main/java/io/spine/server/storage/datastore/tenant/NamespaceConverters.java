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
import io.spine.net.EmailAddress;
import io.spine.net.InternetDomain;

import static io.spine.server.storage.datastore.tenant.Namespace.DOMAIN_PREFIX;
import static io.spine.server.storage.datastore.tenant.Namespace.EMAIL_PREFIX;
import static io.spine.server.storage.datastore.tenant.Namespace.STRING_VALUE_PREFIX;

/**
 * A factory of {@link NamespaceConverter} instances for the particular purposes.
 */
final class NamespaceConverters {

    /**
     * Prevents the utility class instantiation.
     */
    private NamespaceConverters() {
    }

    /**
     * Creates a converter for a namespace and a {@link TenantId} which has the {@code domain}
     * field.
     *
     * <p>Appends the {@link Namespace#DOMAIN_PREFIX "D"} prefix to the result namespace string.
     *
     * @return new instance of the domain-based {@link TenantId} converter
     */
    static NamespaceConverter forDomain() {
        return new DomainNamespaceConverter();
    }

    /**
     * Creates a converter for a namespace and a {@link TenantId} which has the {@code email}
     * field.
     *
     * <p>Appends the {@link Namespace#EMAIL_PREFIX "E"} prefix to the result namespace string.
     *
     * @return new instance of the email-based {@link TenantId} converter
     */
    static NamespaceConverter forEmail() {
        return new EmailNamespaceConverter();
    }

    /**
     * Creates a converter for a namespace and a {@link TenantId} which has the string {@code value}
     * field.
     *
     * <p>Appends the {@link Namespace#STRING_VALUE_PREFIX "V"} prefix to the result namespace
     * string.
     *
     * @return new instance of the string-based {@link TenantId} converter
     */
    static NamespaceConverter forStringValue() {
        return new StringValueNamespaceConverter();
    }

    /**
     * Creates a converter for a custom user-defined namespace, which appears in a single-tenant
     * storage and a {@link TenantId} which has the string {@code value} field.
     *
     * <p>The difference to the {@link #forStringValue() NamespaceConverters.forStringValue()} is
     * that this implementation does not append any type prefix to the result namespace string.
     *
     * @return new instance of the domain-based {@link TenantId} converter
     */
    static NamespaceConverter forCustomNamespace() {
        return new CustomNamespaceConverter();
    }

    /**
     * A converter for the framework-defined namespaces, which are stored with a type prefix.
     */
    abstract static class PrefixedNamespaceToTenantIdConverter extends NamespaceConverter {

        private final String prefix;

        PrefixedNamespaceToTenantIdConverter(String prefix) {
            super();
            this.prefix = prefix;
        }

        @Override
        protected String toString(TenantId tenantId) {
            return prefix + toSignificantString(tenantId);
        }

        @Override
        protected final TenantId toTenantId(String namespace) {
            if (namespace.startsWith(prefix) && namespace.length() > prefix.length()) {
                var significantNamespacePart = namespace.substring(prefix.length());
                return significantStringToTenantId(significantNamespacePart);
            } else {
                return NOT_A_TENANT;
            }
        }

        abstract TenantId significantStringToTenantId(String namespace);

        abstract String toSignificantString(TenantId tenantId);
    }

    private static class DomainNamespaceConverter extends PrefixedNamespaceToTenantIdConverter {

        private DomainNamespaceConverter() {
            super(DOMAIN_PREFIX);
        }

        @Override
        protected String toSignificantString(TenantId tenantId) {
            var value = tenantId.getDomain()
                                .getValue();
            return value;
        }

        @Override
        protected TenantId significantStringToTenantId(String namespace) {
            var domain = InternetDomain.newBuilder()
                    .setValue(namespace)
                    .build();
            var tenantId = TenantId.newBuilder()
                    .setDomain(domain)
                    .build();
            return tenantId;
        }
    }

    private static class EmailNamespaceConverter
            extends PrefixedNamespaceToTenantIdConverter {

        private EmailNamespaceConverter() {
            super(EMAIL_PREFIX);
        }

        @Override
        protected String toSignificantString(TenantId tenantId) {
            var value = tenantId.getEmail()
                                .getValue();
            return value;
        }

        @Override
        protected TenantId significantStringToTenantId(String namespace) {
            var email = EmailAddress.newBuilder()
                    .setValue(namespace)
                    .build();
            var tenantId = TenantId.newBuilder()
                    .setEmail(email)
                    .build();
            return tenantId;
        }
    }

    private static class StringValueNamespaceConverter
            extends PrefixedNamespaceToTenantIdConverter {

        private StringValueNamespaceConverter() {
            super(STRING_VALUE_PREFIX);
        }

        @Override
        protected String toSignificantString(TenantId tenantId) {
            var value = tenantId.getValue();
            return value;
        }

        @Override
        protected TenantId significantStringToTenantId(String namespace) {
            var tenantId = TenantId.newBuilder()
                    .setValue(namespace)
                    .build();
            return tenantId;
        }
    }

    private static class CustomNamespaceConverter extends NamespaceConverter {

        @Override
        protected String toString(TenantId tenantId) {
            var ns = tenantId.getValue();
            return ns;
        }

        @Override
        protected TenantId toTenantId(String namespace) {
            var tenantId = TenantId.newBuilder()
                    .setValue(namespace)
                    .build();
            return tenantId;
        }
    }
}
