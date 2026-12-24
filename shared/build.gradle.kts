import dev.detekt.gradle.Detekt
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.androidLint)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.metro)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

// opt-in browser target of the web spike, see docs/v9-5/WEB_REPORT.md - without the flag no build sees it
val webBuild = providers.gradleProperty("incadentWeb").isPresent

kotlin {
    if (webBuild) {
        @OptIn(ExperimentalWasmDsl::class)
        wasmJs {
            outputModuleName = "incadent"
            browser { commonWebpackConfig { outputFileName = "incadent.js" } }
            binaries.executable()
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
            // silences "Cannot infer a bundle ID" - matches the Android namespace below for one consistent id
            freeCompilerArgs += "-Xbinary=bundleId=com.lyrismet.incadent.shared"
        }
    }

    android {
        namespace = "com.lyrismet.incadent.shared"
        compileSdk =
            libs.versions.android.compileSdk
                .get()
                .toInt()
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
            // compose runtime logs a composition error through android.util.Log, the stub must not hide the real error
            isReturnDefaultValues = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
            implementation(libs.sqldelight.android.driver)
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
            // the remote layer runs on the native Firebase SDK, iOS gets the unavailable stubs until it has its own
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.auth)
            implementation(libs.firebase.firestore)
            implementation(libs.kotlinx.coroutines.play.services)
            implementation(libs.androidx.credentials)
            implementation(libs.androidx.credentials.play.services)
            implementation(libs.googleid)
            implementation(libs.play.review)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.androidx.navigationevent.compose)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)

            implementation(libs.kermit)
            implementation(libs.ktor.client.core)
            implementation(libs.reorderable)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)

            api(libs.circuit.foundation)
            implementation(libs.circuit.serialization)

            implementation(libs.sqldelight.runtime)
            implementation(libs.sqldelight.coroutines.extensions)

            implementation(libs.multiplatform.settings)
            implementation(libs.multiplatform.settings.coroutines)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.multiplatform.settings.test)
            implementation(libs.turbine)
            implementation(libs.circuit.test)
            implementation(libs.ktor.client.mock)
        }
        // real SQL against an in-memory JDBC database, the iOS and device builds use the native drivers instead
        getByName("androidHostTest").dependencies {
            implementation(libs.sqldelight.sqlite.driver)
            // screenshots of composables and presenters that read string resources, both need an android runtime
            implementation(libs.junit)
            implementation(libs.robolectric)
            implementation(libs.roborazzi)
            implementation(libs.roborazzi.compose)
            implementation(libs.compose.ui.test.manifest)
            implementation(libs.konsist)
        }
        iosMain.dependencies {
            implementation(libs.sqldelight.native.driver)
            implementation(libs.ktor.client.darwin)
        }
        if (webBuild) {
            wasmJsMain.dependencies {
                implementation(libs.multiplatform.settings.make.observable)
            }
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
    detektPlugins(libs.compose.rules.detekt)
}

composeCompiler {
    // lists, dates and the domain models are immutable, so a screen state holding them can be skipped when unchanged
    stabilityConfigurationFiles.add(layout.projectDirectory.file("compose-stability.conf"))
}

sqldelight {
    databases {
        create("AppDatabase") {
            packageName.set("com.lyrismet.incadent.db")
            // each released schema is kept as a snapshot, a migration is checked against it
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/databases"))
            verifyMigrations.set(true)
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

tasks.withType<Detekt>().configureEach {
    // Gradle's SourceTask exclude works here (unlike ktlint's, see .editorconfig) but KMP source
    // sets pull in generated code (SQLDelight, Compose resources) that must not be linted
    exclude { it.file.path.contains("/generated/") }
}

tasks.named("check") { dependsOn("cpd") }

// the plain aggregate `detekt` task has no source of its own in a KMP module and reports
// NO-SOURCE unless it's wired to the real per-source-set/per-compilation tasks below - test source
// sets are left out here, since detekt's production-code rules (eg MagicNumber) aren't a good fit
// for test code and this project hasn't opted into a separate test ruleset
tasks.named("detekt") {
    dependsOn(tasks.withType<Detekt>().matching { it.name != "detekt" && !it.name.contains("Test") })
}

ktlint {
    filter {
        exclude { it.file.path.contains("/generated/") }
    }
}

tasks.withType<org.jlleitschuh.gradle.ktlint.tasks.BaseKtLintCheckTask>().configureEach {
    // a glob like "**/build/**" can't match here - generated KMP source dirs are themselves rooted
    // inside build/, so paths relative to them never contain a "build" segment to match against
    exclude { it.file.path.contains("/generated/") }
}

tasks.withType<Test>().configureEach {
    // robolectric's android image and konsist's kotlin compiler share one test jvm
    maxHeapSize = "2g"
    // golden screenshots are checked by default, -ProborazziRecord rewrites them after an intended design change
    val record = providers.gradleProperty("roborazziRecord").isPresent
    systemProperty(if (record) "roborazzi.test.record" else "roborazzi.test.verify", "true")
    systemProperty("roborazzi.record.filePathStrategy", "relativePathFromRoborazziContextOutputDirectory")
    systemProperty(
        "roborazzi.output.dir",
        layout.projectDirectory
            .dir("src/androidHostTest/screenshots")
            .asFile.path,
    )
}

val cpd by configurations.creating

dependencies {
    cpd(libs.pmd.cli)
    cpd(libs.pmd.kotlin)
}

// copy-paste detector over the app sources, a repeated block of 100+ tokens fails unless its files are in cpd-baseline.txt
tasks.register<JavaExec>("cpd") {
    group = "verification"
    classpath = cpd
    mainClass = "net.sourceforge.pmd.cli.PmdCli"
    val sources = layout.projectDirectory.dir("src")
    val report = layout.buildDirectory.file("reports/cpd/cpd.txt")
    val baseline = layout.projectDirectory.file("cpd-baseline.txt")
    inputs.dir(sources)
    inputs.file(baseline)
    outputs.file(report)
    args("cpd", "--minimum-tokens", "100", "--language", "kotlin", "--format", "text", "--no-fail-on-violation")
    args("--report-file", report.get().asFile.path)
    listOf("commonMain", "androidMain", "iosMain").forEach { args("--dir", sources.dir("$it/kotlin").asFile.path) }
    doLast {
        val root = sources.asFile.path + "/"
        // a duplication is named by the files it spans, so it survives line shifts
        val found =
            report
                .get()
                .asFile
                .readText()
                .split(
                    "=====================================================================",
                ).map { block ->
                    Regex("""Starting at line \d+ of (.+\.kt)""")
                        .findAll(block)
                        .map { it.groupValues[1].removePrefix(root) }
                        .sorted()
                        .joinToString(" | ")
                }.filter { it.isNotEmpty() }
                .toSet()
        val known =
            baseline.asFile
                .readLines()
                .filter { it.isNotBlank() && !it.startsWith("#") }
                .toSet()
        val fresh = found - known
        check(fresh.isEmpty()) {
            "new copy-paste, extract it or explain it in cpd-baseline.txt, details in ${report.get().asFile}\n" +
                fresh.joinToString("\n")
        }
    }
}

metro {
    // opt-in graph viewer, run with -PmetroReports - reports are slow to generate so they stay off by default
    if (providers.gradleProperty("metroReports").isPresent) {
        reportsDestination.set(layout.buildDirectory.dir("reports/metro"))
    }
}
