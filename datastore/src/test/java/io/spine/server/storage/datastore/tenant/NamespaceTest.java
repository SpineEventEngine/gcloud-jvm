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
import com.google.common.testing.EqualsTester;
import com.google.common.testing.NullPointerTester;
import io.spine.core.TenantId;
import io.spine.net.EmailAddress;
import io.spine.net.InternetDomain;
import io.spine.server.storage.datastore.ProjectId;
import io.spine.testing.server.storage.datastore.EmulatorTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static io.spine.testing.server.storage.datastore.TestDatastores.defaultLocalProjectId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`Namespace` should")
@EmulatorTest
final class NamespaceTest {

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void testNulls() {
        var defaultProjectId = defaultLocalProjectId();
        var defaultKey = Key.newBuilder(defaultProjectId.value(), "kind", "name")
                .build();
        new NullPointerTester()
                .setDefault(ProjectId.class, defaultProjectId)
                .setDefault(TenantId.class, TenantId.getDefaultInstance())
                .setDefault(Key.class, defaultKey)
                .testStaticMethods(Namespace.class, NullPointerTester.Visibility.PACKAGE);
    }

    @Test
    @DisplayName("not accept empty `TenantId`s")
    void testEmptyTenantId() {
        var emptyId = TenantId.getDefaultInstance();
        assertThrows(IllegalArgumentException.class,
                     () -> Namespace.of(emptyId, true));
    }

    @SuppressWarnings("LocalVariableNamingConvention")
    // Required comprehensive naming
    @Test
    @DisplayName("support equality")
    void testEquals() {
        var aGroupValue = "namespace1";
        var aGroupTenantId = TenantId.newBuilder()
                .setValue(aGroupValue)
                .build();
        var aGroupNamespaceFromTenantId =
                Namespace.of(aGroupTenantId, true, NamespaceConverterFactory.defaults());
        var aGroupNamespaceFromString = Namespace.of(aGroupValue);
        var duplicateAGroupNamespaceFromString = Namespace.of(aGroupValue);

        var bGroupValue = "namespace2";
        var bgGroupEmail = EmailAddress.newBuilder()
                .setValue(bGroupValue)
                .build();
        var bGroupTenantId = TenantId.newBuilder()
                .setEmail(bgGroupEmail)
                .build();
        var bGroupNamespaceFromTenantId = Namespace.of(bGroupTenantId, true);
        // Same string but other type
        var cGroupNamespaceFromString = Namespace.of(bGroupValue);

        new EqualsTester()
                .addEqualityGroup(aGroupNamespaceFromTenantId)
                .addEqualityGroup(aGroupNamespaceFromString, duplicateAGroupNamespaceFromString)
                .addEqualityGroup(bGroupNamespaceFromTenantId)
                .addEqualityGroup(cGroupNamespaceFromString)
                .testEquals();
    }

    @Test
    @DisplayName("restore self to `TenantId`")
    void testToTenantId() {
        var randomTenantIdString = "arbitrary-tenant-id";
        var internetDomain = InternetDomain.newBuilder()
                .setValue(randomTenantIdString)
                .build();
        var domainId = TenantId.newBuilder()
                .setDomain(internetDomain)
                .build();
        var emailAddress = EmailAddress.newBuilder()
                .setValue(randomTenantIdString)
                .build();
        var emailId = TenantId.newBuilder()
                .setEmail(emailAddress)
                .build();
        var stringId = TenantId.newBuilder()
                .setValue(randomTenantIdString)
                .build();
        assertNotEquals(domainId, emailId);
        assertNotEquals(domainId, stringId);
        assertNotEquals(emailId, stringId);

        var fromDomainId = Namespace.of(domainId, true);
        var fromEmailId = Namespace.of(emailId, true);
        var fromStringId = Namespace.of(stringId, true);

        assertNotEquals(fromDomainId, fromEmailId);
        assertNotEquals(fromDomainId, fromStringId);
        assertNotEquals(fromEmailId, fromStringId);

        var domainIdRestored = fromDomainId.toTenantId();
        var emailIdRestored = fromEmailId.toTenantId();
        var stringIdRestored = fromStringId.toTenantId();

        assertEquals(domainId, domainIdRestored);
        assertEquals(emailId, emailIdRestored);
        assertEquals(stringId, stringIdRestored);
    }

    @Test
    @DisplayName("return null if `Key` is empty")
    void testEmptyKey() {
        var projectId = ProjectId.of("project");
        var emptyKey = Key.newBuilder(projectId.value(), "my.type", 42)
                .build();
        var namespace = Namespace.fromNameOf(emptyKey, false);
        assertNull(namespace);
    }

    @Test
    @DisplayName("construct from `Key` in a single-tenant mode")
    void testFromKeySingleTenant() {
        checkConstructFromKey("my.test.single.tenant.namespace.from.key", false);
    }

    @Test
    @DisplayName("construct from `Key` in a multi-tenant mode")
    void testFromKeySingleMultitenant() {
        checkConstructFromKey("Vmy.test.single.tenant.namespace.from.key", true);
    }

    @Test
    @DisplayName("convert self to value-based `TenantId` if created from `String`")
    void testConvertToTenantId() {
        var namespaceString = "my.namespace";

        var expectedId = TenantId.newBuilder()
                .setValue(namespaceString)
                .build();
        var namespace = Namespace.of(namespaceString);
        var actualId = namespace.toTenantId();
        assertEquals(expectedId, actualId);
    }

    private static void checkConstructFromKey(String ns, boolean multitenant) {
        var key = Key.newBuilder("my-simple-project", "any.kind", ns)
                .build();
        var namespace = Namespace.fromNameOf(key, multitenant);
        assertNotNull(namespace);
        assertEquals(ns, namespace.value());
    }
}
