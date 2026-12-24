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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.protobuf.Messages.isDefault;

@DisplayName("`SingleTenantNamespaceSupplier` should")
final class SingleTenantNamespaceSupplierTest {

    @Test
    @DisplayName("produce empty namespace")
    void testProduceEmpty() {
        var supplier = NamespaceSupplier.singleTenant();
        var namespace = supplier.get();
        assertThat(namespace)
                .isNotNull();
        assertThat(namespace.value())
                .isEmpty();
        var tenant = namespace.toTenantId();
        assertThat(isEffectivelyDefault(tenant))
                .isTrue();
    }

    @Test
    @DisplayName("produce custom namespace")
    void testProduceCustom() {
        var namespaceValue = "my-custom-namespace";
        var supplier = NamespaceSupplier.singleTenant(namespaceValue);
        var namespace = supplier.get();
        assertThat(namespace)
                .isNotNull();
        assertThat(namespace.value())
                .isEqualTo(namespaceValue);

        var tenant = namespace.toTenantId();
        assertThat(isEffectivelyDefault(tenant))
                .isFalse();
        assertThat(tenant.getValue())
                .isEqualTo(namespaceValue);
    }

    private static boolean isEffectivelyDefault(TenantId tenant) {
        var domain = tenant.getDomain();
        if (!isDefault(domain)) {
            return false;
        }
        var email = tenant.getEmail();
        if (!isDefault(email)) {
            return false;
        }
        var value = tenant.getValue();
        return value.isEmpty();
    }
}
