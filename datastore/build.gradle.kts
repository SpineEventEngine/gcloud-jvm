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

import io.spine.dependency.lib.GoogleCloud
import io.spine.dependency.local.Base
import io.spine.dependency.local.BaseTypes
import io.spine.dependency.local.CoreJvm
import io.spine.dependency.local.Logging
import io.spine.gradle.publish.IncrementGuard

apply<IncrementGuard>()

dependencies {
    // Google Cloud Datastore
    api(GoogleCloud.datastore) {
        exclude(group = "com.google.protobuf")
        exclude(group = "com.google.guava")
    }
    api(Base.lib)
    api(BaseTypes.lib)

    api(Logging.lib)

    testImplementation(project(":testlib"))

    // The test fixtures of `spine-server` provide the shared contract suites,
    // such as `DefaultEventStoreTest` extended by `DatastoreDefaultEventStoreTest`.
    // The main `spine-server` classes reach the test classpath transitively:
    // the published fixtures variant depends on its own main component.
    //
    // The capability is requested explicitly because `spine-server` publishes its
    // test fixtures under the `io.spine:server-test-fixtures` capability (derived from
    // the `server` module name), which does not match the name the `testFixtures(...)`
    // helper would expect for the `spine-`-prefixed artifact.
    testImplementation(CoreJvm.server) {
        capabilities {
            requireCapability("io.spine:server-test-fixtures")
        }
    }
}

tasks {

    // Turn to `WARN` and investigate duplicates.
    // See: https://github.com/SpineEventEngine/base/issues/657
    val strategy = DuplicatesStrategy.INCLUDE

    processResources { duplicatesStrategy = strategy }
    processTestResources { duplicatesStrategy = strategy }
    jar { duplicatesStrategy = strategy }
}
