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

import io.spine.dependency.test.JUnit
import io.spine.dependency.test.Testcontainers

// This module produces a testing-utility artifact, so it is published under the
// `io.spine.tools` group rather than the production `io.spine.gcloud` group.
// Together with `toolArtifactPrefix = "gcloud-"` in the root `spinePublishing`
// block, this yields the published coordinates `io.spine.tools:gcloud-testlib`.
group = "io.spine.tools"

dependencies {
    JUnit.Jupiter.modules.forEach {
        implementation(it)
    }
    implementation(Testcontainers.lib)
    implementation(Testcontainers.gcloud)
    implementation(project(":datastore"))
}

tasks {

    // Turn to `WARN` and investigate duplicates.
    // See: https://github.com/SpineEventEngine/base/issues/657
    val strategy = DuplicatesStrategy.INCLUDE

    processResources { duplicatesStrategy = strategy }
    processTestResources { duplicatesStrategy = strategy }
    jar { duplicatesStrategy = strategy }
}
