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

import io.spine.testing.UtilityClassTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("`NamespaceConverters` should")
final class NamespaceConvertersTest extends UtilityClassTest<NamespaceConverters> {

    NamespaceConvertersTest() {
        super(NamespaceConverters.class);
    }

    @Test
    @DisplayName("create custom namespace converter")
    void testCustomConverter() {
        var converter = NamespaceConverters.forCustomNamespace();
        var namespace = Namespace.of("namespace");
        var fromInternalConverter = namespace.toTenantId();
        var fromExternalConverter = converter.convert(namespace.value());

        assertEquals(fromInternalConverter, fromExternalConverter);

        var restored = converter.reverse()
                                .convert(fromExternalConverter);
        assertEquals(namespace.value(), restored);
    }
}
