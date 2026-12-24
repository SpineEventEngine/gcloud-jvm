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

@file:Suppress("RemoveRedundantQualifierName")

import io.spine.dependency.boms.BomsPlugin
import io.spine.dependency.build.ErrorProne
import io.spine.dependency.kotlinx.Coroutines
import io.spine.dependency.lib.ApacheHttp
import io.spine.dependency.lib.CommonsCodec
import io.spine.dependency.lib.GoogleApis
import io.spine.dependency.lib.Grpc
import io.spine.dependency.lib.Guava
import io.spine.dependency.lib.Jackson
import io.spine.dependency.kotlinx.AtomicFu
import io.spine.dependency.lib.Caffeine
import io.spine.dependency.lib.JacksonV2
import io.spine.dependency.lib.Protobuf
import io.spine.dependency.lib.Kotlin
import io.spine.dependency.lib.KotlinPoet
import io.spine.dependency.lib.PerfMark
import io.spine.dependency.lib.Slf4J
import io.spine.dependency.local.Base
import io.spine.dependency.local.BaseTypes
import io.spine.dependency.local.Change
import io.spine.dependency.local.Compiler
import io.spine.dependency.local.CoreJvm
import io.spine.dependency.local.Logging
import io.spine.dependency.local.Reflect
import io.spine.dependency.local.TestLib
import io.spine.dependency.local.Time
import io.spine.dependency.local.ToolBase
import io.spine.dependency.local.Validation
import io.spine.dependency.test.JUnit
import io.spine.gradle.checkstyle.CheckStyleConfig
import io.spine.gradle.github.pages.publishApiDocs
import io.spine.gradle.javac.configureErrorProne
import io.spine.gradle.javac.configureJavac
import io.spine.gradle.javadoc.JavadocConfig
import io.spine.gradle.kotlin.applyJvmToolchain
import io.spine.gradle.kotlin.setFreeCompilerArgs
import io.spine.gradle.publish.IncrementGuard
import io.spine.gradle.publish.PublishingRepos
import io.spine.gradle.publish.spinePublishing
import io.spine.gradle.report.coverage.KoverConfig
import io.spine.gradle.report.license.LicenseReporter
import io.spine.gradle.report.pom.PomGenerator
import io.spine.gradle.repo.standardToSpineSdk
import io.spine.gradle.testing.configureLogging
import io.spine.gradle.testing.registerTestTasks
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import org.gradle.jvm.tasks.Jar
import org.gradle.process.ExecOperations

buildscript {
    standardSpineSdkRepositories()

    doForceVersions(configurations)
    configurations {
        all {
            exclude(group = "io.spine", module = "spine-flogger-api")
            exclude(group = "io.spine", module = "spine-logging-backend")
            resolutionStrategy {
                val logging = io.spine.dependency.local.Logging
                val cfg = this@all
                val rs = this@resolutionStrategy
                io.spine.dependency.lib.Jackson.forceArtifacts(project, cfg, rs)
                io.spine.dependency.lib.Jackson.DataFormat.forceArtifacts(project, cfg, rs)
                io.spine.dependency.lib.Jackson.DataType.forceArtifacts(project, cfg, rs)

                // The `JacksonV2` groups are nested objects, so they cannot be
                // reached through a `val` alias of the enclosing object.
                io.spine.dependency.lib.JacksonV2.Core.forceArtifacts(project, cfg, rs)
                io.spine.dependency.lib.JacksonV2.DataType.forceArtifacts(project, cfg, rs)
                io.spine.dependency.lib.JacksonV2.Junior.forceArtifacts(project, cfg, rs)
                io.spine.dependency.lib.JacksonV2.Module.forceArtifacts(project, cfg, rs)
                io.spine.dependency.lib.JacksonV2.DataFormat.forceArtifacts(project, cfg, rs)
                io.spine.dependency.lib.Grpc.forceArtifacts(project, cfg, rs)
                force(
                    io.spine.dependency.lib.Jackson.annotations,
                    io.spine.dependency.lib.Jackson.bom,
                    io.spine.dependency.lib.JacksonV2.bom,
                    io.spine.dependency.lib.Caffeine.lib,
                    // Floor artifacts request the pre-refresh versions;
                    // the Protobuf runtime must never be older than the
                    // refreshed gencode.
                    io.spine.dependency.kotlinx.Coroutines.bom,
                    io.spine.dependency.kotlinx.AtomicFu.lib,
                    io.spine.dependency.lib.Protobuf.javaLib,
                    io.spine.dependency.lib.Grpc.bom,
                    io.spine.dependency.lib.Guava.lib,
                    io.spine.dependency.lib.Kotlin.bom,
                    io.spine.dependency.local.Base.annotations,
                    io.spine.dependency.local.Base.lib,
                    io.spine.dependency.local.Base.environment,
                    io.spine.dependency.local.Base.format,
                    io.spine.dependency.local.Reflect.lib,
                    io.spine.dependency.local.Time.lib,
                    io.spine.dependency.local.Time.javaExtensions,
                    // The Time plugin, which the CoreJvm Compiler plugin applies, adds
                    // `spine-time` to modules at the version recorded when the Time
                    // plugin was built. Without the force, the CoreJvm Compiler plugin
                    // brings in a snapshot of the Time plugin, and the POMs would
                    // depend on a `spine-time` snapshot.
                    io.spine.dependency.local.Time.gradlePlugin,
                    io.spine.dependency.local.Compiler.api,
                    io.spine.dependency.local.Compiler.pluginLib,
                    io.spine.dependency.local.Compiler.gradleApi,
                    io.spine.dependency.local.Compiler.params,
                    // The Compiler plugin and the CoreJvm Compiler plugin request the
                    // ToolBase family at different versions, which `failOnVersionConflict()`
                    // rejects. Without that check, Gradle would pick the snapshot the CoreJvm
                    // Compiler plugin requests, since it ranks snapshots above milestones.
                    io.spine.dependency.local.ToolBase.archive,
                    io.spine.dependency.local.ToolBase.code,
                    io.spine.dependency.local.ToolBase.fs,
                    io.spine.dependency.local.ToolBase.gradlePluginApi,
                    io.spine.dependency.local.ToolBase.javaCode,
                    io.spine.dependency.local.ToolBase.jvmTools,
                    io.spine.dependency.local.ToolBase.pluginBase,
                    io.spine.dependency.local.ToolBase.protoCode,
                    io.spine.dependency.local.ToolBase.protobufSetupPlugins,
                    io.spine.dependency.local.ToolBase.rootGradlePlugins,
                    io.spine.dependency.local.CoreJvm.server,
                    logging.lib,
                    logging.libJvm,
                    logging.grpcContext,
                    io.spine.dependency.local.Validation.runtime,
                )
            }
        }
    }

    dependencies {
        classpath(enforcedPlatform(io.spine.dependency.lib.Grpc.bom))
        classpath(enforcedPlatform(io.spine.dependency.kotlinx.Coroutines.bom))
        classpath(io.spine.dependency.local.Compiler.pluginLib)
        classpath(io.spine.dependency.local.CoreJvmCompiler.gradlePlugin)
    }
}

plugins {
    `java-library`
    kotlin("jvm")
    idea
    protobuf
    errorprone
    //`gradle-doctor`
}
apply<BomsPlugin>()

repositories.standardToSpineSdk()

spinePublishing {
    modules = setOf(
        "datastore",
        "testlib",
        "pubsub"
    )
    // The `testlib` module is published under the `io.spine.tools` group (set in
    // its own build file). For tool-group modules `spinePublishing` uses
    // `toolArtifactPrefix` instead of the default `spine-` prefix, producing the
    // artifact ID `gcloud-testlib`. No other module belongs to `io.spine.tools`,
    // so this prefix affects `testlib` only.
    toolArtifactPrefix = "gcloud-"
    destinations = with(PublishingRepos) {
        setOf(
            cloudArtifactRegistry,
            gitHub("gcloud-jvm")
        )
    }
}

allprojects {
    apply {
        plugin("idea")
        plugin("project-report")
    }

    apply(from = "$rootDir/version.gradle.kts")
    group = "io.spine.gcloud"
    version = extra["versionToPublish"]!!
}

subprojects {
    repositories.standardToSpineSdk()
    applyPlugins()
    forceConfigurations()

    val javaVersion = BuildSettings.javaVersion
    setupJava(javaVersion)
    setupKotlin(javaVersion)

    defineDependencies()

    val generated = "$projectDir/generated"
    setupTestTasks()
    setupPublishing()
    configureTaskDependencies()
}

KoverConfig.applyTo(project)
PomGenerator.applyTo(project)
LicenseReporter.mergeAllReports(project)

/**
 * Applies plugins common to all modules to this subproject.
 */
fun Project.applyPlugins() {
    apply {
        plugin("java-library")
        // Coverage via Kover (JaCoCo engine through `useJacoco(...)`), aggregated
        // at the root by `KoverConfig`. Matches `io.spine.dependency.test.Kover.id`.
        plugin("org.jetbrains.kotlinx.kover")
        plugin("com.google.protobuf")
        plugin("net.ltgt.errorprone")
        plugin("kotlin")
        plugin("pmd")
        plugin("maven-publish")
        plugin("pmd-settings")
        plugin("dokka-setup")
        plugin("io.spine.core-jvm")
    }

    apply<IncrementGuard>()
    apply<BomsPlugin>()

    LicenseReporter.generateReportIn(project)
    JavadocConfig.applyTo(project)
    CheckStyleConfig.applyTo(project)
}

/**
 * Configures Java tasks in this project.
 */
fun Project.setupJava(javaVersion: JavaLanguageVersion) {
    java {
        toolchain.languageVersion.set(javaVersion)
    }
    tasks {
        withType<JavaCompile>().configureEach {
            configureJavac()
            configureErrorProne()
        }
        withType<Jar>().configureEach {
            duplicatesStrategy = DuplicatesStrategy.INCLUDE
        }
    }
}

/**
 * Configures Kotlin tasks in this project.
 */
fun Project.setupKotlin(javaVersion: JavaLanguageVersion) {
    kotlin {
        applyJvmToolchain(javaVersion.asInt())
        explicitApi()
        compilerOptions {
            jvmTarget.set(BuildSettings.jvmTarget)
            setFreeCompilerArgs()
        }
    }
}

/**
 * Names of the modules whose tests run against the Docker-based Datastore Emulator.
 *
 * For these modules a missing Docker environment is a build failure rather than a
 * reason to skip tests: without the emulator the suites verify nothing, so a "passed"
 * run would be misleading. See [CheckDockerAvailable].
 *
 * Declared as a function rather than a top-level `val` so that it is safe to call from
 * the `subprojects {}` configuration, which runs before a top-level property initializer
 * further down the script would have executed.
 */
fun dockerDependentModules() = setOf("datastore", "testlib")

/**
 * Fails the build unless a Docker environment is available for launching the
 * Datastore Emulator used by tests.
 *
 * Wired as a dependency of the `Test` tasks in [dockerDependentModules] so that an
 * environment without Docker cannot produce a misleading "tests passed" result.
 *
 * The sole exemption is the Windows CI runner, which sets `WINDOWS_CI_NO_DOCKER` because it
 * cannot launch the Linux emulator container. There the gate passes, and the emulator tests
 * are skipped by `EmulatorCondition` in `:testlib`, which reads the same variable.
 */
abstract class CheckDockerAvailable : DefaultTask() {

    /** The name of the gated module, used in the failure message. */
    @get:Input
    abstract val moduleName: Property<String>

    @get:Inject
    abstract val execOperations: ExecOperations

    private companion object {

        /**
         * The environment variable the Windows CI job sets to signal that the runner cannot
         * launch the Docker-based Datastore Emulator.
         *
         * Kept in sync with `EmulatorCondition` in `:testlib`, which reads the same variable.
         */
        const val WINDOWS_CI_NO_DOCKER = "WINDOWS_CI_NO_DOCKER"
    }

    @TaskAction
    fun check() {
        if (windowsCiWithoutDocker()) {
            logger.lifecycle(
                "Skipping the Docker requirement for `:${moduleName.get()}`: " +
                    "`$WINDOWS_CI_NO_DOCKER` is set, so the Datastore Emulator tests are " +
                    "skipped on this runner."
            )
            return
        }
        if (dockerAvailable()) {
            return
        }
        val module = moduleName.get()
        throw GradleException(
            """
            No Docker environment is available, but the tests of `:$module` require one.

            These tests exercise the Datastore Emulator running inside a Docker container.
            Without Docker they verify nothing, so the build fails here instead of passing
            silently. Install Docker (or start the Docker daemon) and run the build again.

            The only exemption is the Windows CI runner, which sets `$WINDOWS_CI_NO_DOCKER`
            (it cannot launch the Linux emulator container); there this gate passes and the
            emulator tests are skipped by `EmulatorCondition` in `:testlib`.
            """.trimIndent()
        )
    }

    /**
     * Tells whether the Windows CI runner signalled, via the `WINDOWS_CI_NO_DOCKER`
     * environment variable, that the Docker-based Datastore Emulator is unavailable there.
     *
     * Kept in sync with `EmulatorCondition` in `:testlib`, which reads the same variable to
     * skip the emulator tests on that runner.
     */
    private fun windowsCiWithoutDocker(): Boolean =
        System.getenv(WINDOWS_CI_NO_DOCKER).toBoolean()

    /**
     * Returns `true` if `docker info` reports a reachable Docker daemon.
     *
     * Any failure to even start the `docker` executable (for example, it is not
     * installed) is treated as "no Docker available".
     */
    private fun dockerAvailable(): Boolean = try {
        val sink = ByteArrayOutputStream()
        val result = execOperations.exec {
            commandLine(dockerInfoCommand())
            standardOutput = sink
            errorOutput = sink
            isIgnoreExitValue = true
        }
        result.exitValue == 0
    } catch (_: Exception) {
        false
    }

    /**
     * The command that probes the Docker daemon, resolved for the current OS.
     *
     * On Windows the check is routed through `cmd /c` so that the `docker`
     * executable is resolved via `PATH`/`PATHEXT` (i.e. `docker.exe` provided by
     * Docker Desktop); a bare program name is not reliably resolved otherwise. On
     * other systems `docker` is invoked directly.
     */
    private fun dockerInfoCommand(): List<String> {
        val onWindows = System.getProperty("os.name").startsWith("Windows", ignoreCase = true)
        return if (onWindows) {
            listOf("cmd", "/c", "docker", "info")
        } else {
            listOf("docker", "info")
        }
    }
}

/**
 * Names of the modules whose tests can additionally run against a *remote* Google Cloud
 * backend — the Datastore service — authenticating with the `spine-dev.json`
 * service-account credential that `copyCredentials` places in their test resources.
 *
 * Unlike [dockerDependentModules], a missing credential is reported as a warning rather
 * than a build failure: the remote suites are written to be skipped when the file is
 * absent (see `README.md`), so a local build without it is legitimate. See
 * [CheckCredentialsAvailable].
 *
 * Declared as a function for the same reason as [dockerDependentModules].
 */
fun credentialDependentModules() = setOf("datastore", "testlib")

/**
 * Warns when the `spine-dev.json` credential is missing from the project root.
 *
 * The `copyCredentials` task copies that file into a module's test resources only when it
 * exists; when it does not, the `Copy` task is skipped as `NO-SOURCE` without any output,
 * and the remote Google Cloud tests stop running with no trace in the build log. Wired as
 * a dependency of the `Test` tasks in [credentialDependentModules], this gate restores a
 * visible signal.
 *
 * It only warns — see [credentialDependentModules] for why a missing credential is not a
 * build failure.
 */
abstract class CheckCredentialsAvailable : DefaultTask() {

    /** The name of the module whose remote tests use the credential. */
    @get:Input
    abstract val moduleName: Property<String>

    /** The absolute path of the `spine-dev.json` credential expected at the project root. */
    @get:Input
    abstract val credentialsPath: Property<String>

    @TaskAction
    fun check() {
        if (File(credentialsPath.get()).exists()) {
            return
        }
        val module = moduleName.get()
        logger.warn(
            """

            WARNING: `spine-dev.json` was not found at the project root.

            The remote Google Cloud tests of `:$module` authenticate with this
            service-account credential. Without it, `copyCredentials` copies nothing and
            those tests are skipped or fail — so the build can pass while verifying less
            than it appears to.

            Provide the file at the project root to run them; CI decrypts it automatically
            via `config/scripts/decrypt.sh`. See `README.md`.
            """.trimIndent()
        )
    }
}

/**
 * Configures test tasks in this project.
 */
fun Project.setupTestTasks() {
    val gatedModule = name.takeIf { it in dockerDependentModules() }
    val dockerGate = gatedModule?.let { module ->
        tasks.register<CheckDockerAvailable>("checkDockerAvailable") {
            moduleName.set(module)
        }
    }
    val credentialModule = name.takeIf { it in credentialDependentModules() }
    val credentialsGate = credentialModule?.let { module ->
        val credentialsFile = "$rootDir/spine-dev.json"
        tasks.register<CheckCredentialsAvailable>("checkCredentialsAvailable") {
            moduleName.set(module)
            credentialsPath.set(credentialsFile)
        }
    }
    tasks {
        registerTestTasks()
        test {
            useJUnitPlatform { includeEngines("junit-jupiter") }
            configureLogging()
        }
        dockerGate?.let { gate ->
            withType<Test>().configureEach {
                dependsOn(gate)
            }
        }
        credentialsGate?.let { gate ->
            withType<Test>().configureEach {
                dependsOn(gate)
            }
        }

        val copyCredentials = register<Copy>("copyCredentials") {
            val resourceDir = "$projectDir/src/test/resources"
            val fileName = "spine-dev.json"
            val sourceFile = file("$rootDir/$fileName")

            from(sourceFile)
            into(resourceDir)
        }
        processTestResources {
            dependsOn(copyCredentials)
        }
    }
}

/**
 * Defines dependencies of this subproject.
 */
fun Project.defineDependencies() {
    dependencies {
        ErrorProne.apply {
            errorprone(core)
        }
        implementation(CoreJvm.server)

        implementation(Validation.runtime)

        testImplementation(JUnit.Jupiter.engine)
        // Put the JUnit Platform launcher on the test runtime classpath explicitly.
        // Gradle's auto-provisioned launcher is not pinned to the forced JUnit 6
        // platform here, which otherwise fails with "Failed to load JUnit Platform".
        testRuntimeOnly(JUnit.Platform.launcher)
        // Testcontainers logs through SLF4J. Provide a runtime SLF4J binding so the
        // container logs are emitted (and the "No SLF4J providers were found" warning
        // does not appear) when running the Datastore Emulator-based tests.
        testRuntimeOnly(Slf4J.simple)
        testImplementation(TestLib.lib)

        testImplementation(CoreJvm.serverTestLib)
        // Provides the generated test proto types and reusable test base classes
        // previously taken from the `spine-server` test (`:test`) classifier artifact.
        // The test fixtures are published under the `io.spine:server-test-fixtures`
        // capability, so we request that variant explicitly.
        testImplementation(CoreJvm.server) {
            capabilities {
                requireCapability("io.spine:server-test-fixtures")
            }
        }
    }
}

/**
 * Forces dependencies of this project.
 */
fun Project.forceConfigurations() {
    configurations {
        forceVersions()
        excludeProtobufLite()

        all {
            resolutionStrategy {
                /* The gRPC artifacts are version-less and get their versions from the
                   gRPC BOM. We force the whole set via `forceArtifacts()` and pin the BOM
                   to keep a single gRPC version across modules and the compiler plugins. */
                Grpc.forceArtifacts(project, this@all, this@resolutionStrategy)
                Jackson.forceArtifacts(project, this@all, this@resolutionStrategy)
                Jackson.DataType.forceArtifacts(project, this@all, this@resolutionStrategy)
                Jackson.DataFormat.forceArtifacts(project, this@all, this@resolutionStrategy)
                // The `google-cloud-*` libraries pull additional gRPC artifacts
                // (`grpc-alts`, `grpc-xds`, `grpc-grpclb`, `grpc-services`, etc.) at an
                // older version. Align the `io.grpc` group with the version defined by the
                // gRPC BOM forced above. The `grpc-kotlin-*` artifacts are versioned
                // independently (see `GrpcKotlin`), so they are left untouched.
                eachDependency {
                    if (requested.group == "io.grpc" && !requested.name.contains("kotlin")) {
                        useVersion(Grpc.version)
                    }
                }
                exclude("io.spine", "spine-validate")
                JacksonV2.Core.forceArtifacts(project, this@all, this@resolutionStrategy)
                JacksonV2.DataType.forceArtifacts(project, this@all, this@resolutionStrategy)
                JacksonV2.DataFormat.forceArtifacts(project, this@all, this@resolutionStrategy)
                JacksonV2.Module.forceArtifacts(project, this@all, this@resolutionStrategy)
                force(
                    Kotlin.bom,
                    KotlinPoet.lib,
                    KotlinPoet.ksp,
                    Coroutines.bom,
                    AtomicFu.lib,
                    Protobuf.javaLib,
                    Caffeine.lib,
                    Jackson.bom,
                    JacksonV2.bom,
                    JUnit.bom,
                    Jackson.annotations,
                    Grpc.ProtocPlugin.artifact,
                    Grpc.bom,
                    Guava.lib,
                    // The `proto-google-cloud-*` libraries bring an older `failureaccess`
                    // than the one used by the forced Guava version above.
                    "com.google.guava:failureaccess:1.0.3",

                    Base.lib,
                    Base.annotations,
                    Base.environment,
                    Base.format,
                    Reflect.lib,
                    Validation.runtime,
                    Time.lib,
                    Time.javaExtensions,
                    Logging.lib,
                    Logging.libJvm,
                    Logging.grpcContext,
                    BaseTypes.lib,
                    Change.lib,
                    TestLib.lib,
                    ToolBase.pluginBase,
                    CoreJvm.server,
                    Compiler.api,
                    Compiler.pluginLib,
                    Compiler.gradleApi,
                    Compiler.params,

                    GoogleApis.AuthLibrary.credentials,
                    GoogleApis.AuthLibrary.oAuth2Http,
                    GoogleApis.commonProtos,
                    GoogleApis.common,

                    ApacheHttp.core,
                    CommonsCodec.lib,
                    PerfMark.api
                )
            }
        }
    }
}

/**
 * Configures publishing for this subproject.
 */
fun Project.setupPublishing() {
    publishApiDocs {
        rootFolder.set(rootDir)
    }
}

