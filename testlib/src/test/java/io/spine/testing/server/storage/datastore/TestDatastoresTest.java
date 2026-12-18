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

package io.spine.testing.server.storage.datastore;

import io.spine.io.Resource;
import io.spine.server.storage.datastore.ProjectId;
import io.spine.testing.UtilityClassTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.testing.server.storage.datastore.TestDatastores.DEFAULT_LOCAL_PROJECT_ID;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@DisplayName("`TestDatastores` utility should")
@EmulatorTest
class TestDatastoresTest extends UtilityClassTest<TestDatastores> {

    TestDatastoresTest() {
        super(TestDatastores.class);
    }

    @Nested
    @DisplayName("create a `Datastore` connected to the Docker-based Datastore emulator running with")
    class CreateLocalDatastore {

        @Test
        @DisplayName("the default project ID")
        void atDefaultAddress() {
            var datastore = TestDatastores.local();
            var project = datastore.getOptions().getProjectId();
            assertThat(project).isEqualTo(DEFAULT_LOCAL_PROJECT_ID.value());
        }

        @Test
        @DisplayName("a custom project ID")
        void atCustomPortWithCustomId() {
            var id = "the-test-project";
            var projectId = ProjectId.of(id);
            var datastore = TestDatastores.local(projectId);

            var options = datastore.getOptions();

            var actualProjectId = options.getProjectId();
            assertThat(actualProjectId).isEqualTo(id);
        }
    }

    @Nested
    @DisplayName("create a `Datastore` connected to the remote Datastore described by")
    class CreateRemoteDatastore {

        private static final String SPINE_DEV_JSON = "spine-dev.json";
        private static final String PROJECT_ID = "spine-dev";

        /**
         * Skips these tests when the service-account credential is absent.
         *
         * <p>The credential is copied into test resources only on machines and CI jobs
         * that have it, and the root build script treats its absence as a warning rather
         * than a failure, expecting the remote suites to skip. This assumption restores
         * that contract.
         */
        @BeforeEach
        void requireCredential() {
            assumeTrue(
                    localResource(SPINE_DEV_JSON).exists(),
                    "The `" + SPINE_DEV_JSON + "` credential is not available."
            );
        }

        @Test
        @DisplayName("the service account resource at path")
        void byResourceAtPath() {
            var datastore = TestDatastores.remote(SPINE_DEV_JSON);
            var projectId = datastore.getOptions()
                                     .getProjectId();
            assertThat(projectId).isEqualTo(PROJECT_ID);
        }

        @Test
        @DisplayName("the service account resource")
        void byResource() {
            var serviceAccount = localResource(SPINE_DEV_JSON);
            var datastore = TestDatastores.remote(serviceAccount);
            var projectId = datastore.getOptions()
                                     .getProjectId();
            assertThat(projectId).isEqualTo(PROJECT_ID);
        }
    }

    @Test
    @DisplayName("throw an `ISE` when can't properly parse account credentials from resource")
    void throwOnInvalidResource() {
        var resource = localResource("random.json");
        assertThrows(IllegalStateException.class, () -> TestDatastores.remote(resource));
    }

    private static Resource localResource(String path) {
        return Resource.file(path, TestDatastoresTest.class.getClassLoader());
    }
}
