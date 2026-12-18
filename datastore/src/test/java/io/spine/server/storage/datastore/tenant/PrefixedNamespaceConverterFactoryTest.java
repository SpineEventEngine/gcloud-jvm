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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.server.storage.datastore.tenant.NamespaceConverter.NOT_A_TENANT;

@DisplayName("PrefixedNamespaceConverterFactory should")
final class PrefixedNamespaceConverterFactoryTest {

    @Test
    @DisplayName("ignore namespaces which do not start from the prefix")
    void ignoreNonMatching() {
        var prefix = "in";
        var factory = new PrefixedNamespaceConverterFactory(prefix, NamespaceConverterFactory.defaults());
        var converter = factory.get(true);
        var matchingTenant = converter.convert(prefix + ".Vstring");
        assertThat(matchingTenant.getValue()).isEqualTo("string");

        var nonMatchingTenant = converter.convert("ABCDE");
        assertThat(nonMatchingTenant).isSameInstanceAs(NOT_A_TENANT);
    }

    @Test
    @DisplayName("ignore namespaces which contain only the prefix")
    void ignoreSolePrefix() {
        var prefix = "pro";
        var factory = new PrefixedNamespaceConverterFactory(prefix, NamespaceConverterFactory.defaults());
        var converter = factory.get(true);
        var nonMatchingTenant = converter.convert(prefix);
        assertThat(nonMatchingTenant).isSameInstanceAs(NOT_A_TENANT);
    }

    @Test
    @DisplayName("ignore namespaces a longer prefix")
    void ignoreLongerPrefix() {
        var prefix = "pre";
        var factory = new PrefixedNamespaceConverterFactory(prefix, NamespaceConverterFactory.defaults());
        var converter = factory.get(true);
        var nonMatchingTenant = converter.convert("pre-processing");
        assertThat(nonMatchingTenant).isSameInstanceAs(NOT_A_TENANT);
    }
}
