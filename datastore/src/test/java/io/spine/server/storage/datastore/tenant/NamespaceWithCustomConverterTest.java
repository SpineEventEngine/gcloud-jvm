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

import com.google.cloud.datastore.Key;
import io.spine.core.TenantId;
import io.spine.server.storage.datastore.ProjectId;
import io.spine.string.Stringifier;
import io.spine.string.Stringifiers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DisplayName("`Namespace` with custom converter should")
final class NamespaceWithCustomConverterTest {

    private static final ProjectId PROJECT_ID = ProjectId.of("arbitraryproject");
    @SuppressWarnings("UnnecessaryLambda")
    private static final NamespaceConverterFactory factory = multitenant -> new CustomNamespaceConverter();

    @Test
    @DisplayName("construct from `TenantId`")
    void testFromTenantId() {
        var ns = "my.test.namespace.from.tenant.id";
        var tenantId = TenantId.newBuilder()
                .setValue(ns)
                .build();
        var multitenant = true;
        var namespace = Namespace.of(tenantId, multitenant, factory);
        var converter = factory.get(multitenant);
        assertNotNull(converter);
        assertEquals(converter.reverse()
                              .convert(tenantId), namespace.value());
    }

    @Test
    @DisplayName("construct from `Key`")
    void testFromKey() {
        var ns = "my.test.namespace.from.key";
        var key = Key.newBuilder(PROJECT_ID.value(), "some.kind", ns).build();
        var namespace = Namespace.fromNameOf(key, true, factory);
        assertNotNull(namespace);
        assertEquals(ns, namespace.value());
    }

    @Test
    @DisplayName("restore to `TenantId`")
    void testToTenantId() {
        var ns = "my.test.namespace.to.tenant.id";
        var tenantId = TenantId.newBuilder()
                .setValue(ns)
                .build();
        var namespace = Namespace.of(tenantId, true, factory);
        assertEquals(tenantId, namespace.toTenantId());
    }

    /**
     * An example of custom {@link NamespaceConverter}.
     *
     * <p>Note that this implementation uses the default
     * {@link Stringifier Stringifier} for the conversion, which is not acceptable
     * to use in production code, but good enough for these tests.
     */
    private static class CustomNamespaceConverter extends NamespaceConverter {

        @Override
        protected String toString(TenantId tenantId) {
            return Stringifiers.toString(tenantId);
        }

        @Override
        protected TenantId toTenantId(String namespace) {
            return Stringifiers.fromString(namespace, TenantId.class);
        }
    }
}
