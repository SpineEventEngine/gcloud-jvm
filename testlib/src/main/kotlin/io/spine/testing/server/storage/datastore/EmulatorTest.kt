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

package io.spine.testing.server.storage.datastore

import org.junit.jupiter.api.extension.ExtendWith

/**
 * Marks a test class that exercises the Docker-based Datastore Emulator.
 *
 * Such a test is skipped on the **Windows CI** runner, which cannot launch the Linux
 * container that hosts the emulator. That runner signals the limitation by setting the
 * [EmulatorCondition.WINDOWS_CI_NO_DOCKER] environment variable; [EmulatorCondition] reads it
 * and disables the annotated class cleanly — before its `static` initializers (which often
 * open a Datastore connection) would run.
 *
 * In every other environment — developer machines on any OS and the Ubuntu CI runner — Docker
 * is **mandatory**. Its absence there is a build failure raised by the `checkDockerAvailable`
 * Gradle task, not a silent skip, so a green build never hides un-exercised emulator tests.
 *
 * Apply this to every test class that touches the emulator (directly, through a base class, or
 * via a `static` factory field).
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@ExtendWith(EmulatorCondition::class)
public annotation class EmulatorTest
