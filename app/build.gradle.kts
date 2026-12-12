import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.code7.wordoftheworld"
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 1
            }
    }

    defaultConfig {
        applicationId = "com.code7.wordoftheworld"
        minSdk = 26
        targetSdk = 37
        versionCode = System.getenv("ANDROID_VERSION_CODE")?.toInt() ?: 1
        versionName = System.getenv("ANDROID_VERSION_NAME") ?: "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Play upload key: CI (android-release.yml) exports ANDROID_UPLOAD_KEYSTORE and the passwords
    // from GitHub secrets. Without them, release builds keep the fallback below (task 907).
    val uploadKeystore = System.getenv("ANDROID_UPLOAD_KEYSTORE")
    signingConfigs {
        if (uploadKeystore != null) {
            create("upload") {
                storeFile = file(uploadKeystore)
                storeType = "pkcs12"
                storePassword = System.getenv("ANDROID_UPLOAD_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_UPLOAD_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (uploadKeystore != null) signingConfig = signingConfigs["upload"]
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("user.timezone", "UTC")
                // Every Robolectric test starts the app, which loads the bundled 365-word pack; the
                // default 512 MB heap runs out part-way through the suite.
                it.maxHeapSize = "3g"
            }
        }
    }

    lint {
        abortOnError = true
    }

    sourceSets {
        // The pack fixture is shared with :shared's host tests.
        getByName("test").resources.directories.add("../shared/src/androidHostTest/resources")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

ktlint {
    version.set(libs.versions.ktlint)
    android.set(true)
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.files("config/detekt/detekt.yml"))
    source.setFrom("src/main/java", "src/test/java")
}

roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.cmp.components.resources)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Room and DataStore types are part of the shared data layer's API
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.datastore.preferences.core)
    implementation(libs.kotlinx.io.core)

    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)

    // Material Icons Extended
    implementation(libs.androidx.compose.material.icons.extended)

    // Ktor
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)

    // Serialization
    implementation(libs.kotlinx.serialization.json)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.datetime)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)

    // Room testing
    testImplementation(libs.androidx.room.testing)

    // WorkManager testing
    testImplementation(libs.androidx.work.testing)

    // Ktor client mock
    testImplementation(libs.ktor.client.mock)

    // Coroutines test
    testImplementation(libs.kotlinx.coroutines.test)

    // Turbine
    testImplementation(libs.turbine)

    // Test Ext JUnit
    testImplementation(libs.androidx.test.ext.junit)

    // Screenshot goldens
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)

    debugImplementation(libs.androidx.compose.ui.test.manifest)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}

// The UI moved to :shared, but its tests (and goldens) stay here and use the same `internal` test tags and
// content composables as before the move, so :shared counts as a friend module of the test compilations.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    val testCompilations =
        listOf("compileDebugUnitTestKotlin", "compileReleaseUnitTestKotlin", "compileDebugAndroidTestKotlin")
    if (name in testCompilations) {
        friendPaths.from(
            project(":shared").layout.buildDirectory.file(
                "intermediates/compile_library_classes_jar/androidMain/bundleAndroidMainClassesToCompileJar/classes.jar",
            ),
        )
    }
}
