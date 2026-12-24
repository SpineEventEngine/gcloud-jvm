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

package io.spine.server.storage.datastore;

import com.google.cloud.datastore.Datastore;
import com.google.common.testing.EqualsTester;
import com.google.common.testing.NullPointerTester;
import io.spine.testing.server.storage.datastore.EmulatorTest;
import io.spine.testing.server.storage.datastore.TestDatastores;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static io.spine.testing.server.storage.datastore.TestDatastores.local;

@DisplayName("`ProjectId` should")
@EmulatorTest
final class ProjectIdTest {

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void testNulls() {
        new NullPointerTester()
                .setDefault(Datastore.class, TestDatastores.local())
                .testStaticMethods(ProjectId.class, NullPointerTester.Visibility.PACKAGE);
    }

    @Test
    @DisplayName("support equality")
    void testEquals() {
        var a1 = ProjectId.of("a");
        var a2 = ProjectId.of(datastore("a"));

        var b1 = ProjectId.of("b");
        var b2 = ProjectId.of(datastore("b"));

        new EqualsTester()
                .addEqualityGroup(a1, a2)
                .addEqualityGroup(b1, b2)
                .testEquals();
    }

    @Test
    @DisplayName("support `toString()`")
    void testToString() {
        var value = "my-fancy-project-id";
        var projectId = ProjectId.of(value);
        var idAsString = projectId.toString();

        assertThat(idAsString).contains(value);
    }

    private static Datastore datastore(String projectId) {
        var options = local().getOptions()
                .toBuilder()
                .setProjectId(projectId)
                .build();
        var datastore = options.getService();
        return datastore;
    }
}
