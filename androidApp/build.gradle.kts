import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

// the config file is not in git, a build without it just has no firebase
if (file("google-services.json").exists()) {
    // the perf plugin 2.0.1 needs the Transform api that AGP 9 removed, so only its library is used
    listOf(libs.plugins.googleServices, libs.plugins.firebaseCrashlytics).forEach {
        apply(plugin = it.get().pluginId)
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

// -PincadentSync builds the app of the sync branch, installed next to the store app with its own database
val syncBuild = providers.gradleProperty("incadentSync").isPresent

fun versionCodeOf(versionName: String): Int {
    val (major, minor, patch, revision) = versionName.split(".").map { it.toIntOrNull() ?: 0 } + listOf(0, 0, 0, 0)
    return major * 1_000_000 + minor * 10_000 + patch * 100 + revision
}

dependencies {
    implementation(project(":shared"))
    // the shared detekt.yml configures the Compose rules, so every module that reads it needs the plugin
    detektPlugins(libs.compose.rules.detekt)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.kotlinx.coroutines.core)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.perf)
    implementation(libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

android {
    namespace = "com.lyrismet.incadent"
    // lint also scans the shared module, where almost all the code lives
    lint { checkDependencies = true }
    compileSdk =
        libs.versions.android.compileSdk
            .get()
            .toInt()

    defaultConfig {
        applicationId = "com.lyrismet.incadent"
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.android.targetSdk
                .get()
                .toInt()
        versionName = "0.9.5.1"
        // 0.8 -> 80000, 1.2.3 -> 1020300, 0.9.0.1 -> 90001, so every new versionName installs over the one before it
        versionCode = versionCodeOf(versionName.orEmpty())
        if (syncBuild) {
            applicationIdSuffix = ".sync"
            versionNameSuffix = "-sync"
        }
        manifestPlaceholders["appLabel"] = if (syncBuild) "Incadent Sync" else "@string/app_name"
    }
    // the release key comes from the environment, a build without it is simply unsigned
    val signingStoreFile = System.getenv("SIGNING_STORE_FILE")
    signingConfigs {
        if (signingStoreFile != null) {
            create("release") {
                storeFile = file(signingStoreFile)
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            }
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}
