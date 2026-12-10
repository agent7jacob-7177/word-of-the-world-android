plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.android.lint)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.kover)
}

// ADR 0002 (tech-updates-android): iOS 18 minimum.
private val iosMinVersion = "18.0"

kotlin {
    android {
        namespace = "com.code7.wordoftheworld.shared"
        compileSdk {
            version =
                release(37) {
                    minorApiLevel = 1
                }
        }
        minSdk = 26

        withHostTest {
            isIncludeAndroidResources = true
        }

        // Compose Multiplatform resources are packaged as Android assets.
        androidResources {
            enable = true
        }

        lint {
            abortOnError = true
            warningsAsErrors = false
        }
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.compilerOptions {
            freeCompilerArgs.add("-Xoverride-konan-properties=osVersionMin.${target.konanTarget.name}=$iosMinVersion")
        }
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.cmp.runtime)
            implementation(libs.cmp.foundation)
            implementation(libs.cmp.ui)
            implementation(libs.cmp.ui.tooling.preview)
            implementation(libs.cmp.material3)
            implementation(libs.cmp.material.icons.extended)
            implementation(libs.cmp.components.resources)
            implementation(libs.cmp.lifecycle.viewmodel.compose)
            implementation(libs.cmp.lifecycle.runtime.compose)
            implementation(libs.cmp.navigation.compose)
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
            implementation(libs.androidx.datastore.preferences.core)
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.io.core)
        }
        androidMain.dependencies {
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.sqlite.framework)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.kotlinx.coroutines.android)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.junit)
            implementation(libs.robolectric)
            implementation(libs.androidx.test.core)
            implementation(libs.androidx.room.testing)
            implementation(libs.ktor.client.mock)
            implementation(libs.turbine)
        }
    }
}

dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
}

compose.resources {
    packageOfResClass = "com.code7.wordoftheworld.resources"
    // :app's notification worker reads the shared strings.
    publicResClass = true
}

room {
    schemaDirectory("$projectDir/schemas")
}

tasks.withType<Test>().configureEach {
    systemProperty("user.timezone", "UTC")
    maxHeapSize = "3g"
}

ktlint {
    version.set(libs.versions.ktlint)
    // KSP adds Room's generated sources to the KMP source sets.
    filter { exclude { it.file.path.contains("/build/generated/") } }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.files("config/detekt/detekt.yml"))
    source.setFrom(
        "src/commonMain/kotlin",
        "src/commonTest/kotlin",
        "src/androidMain/kotlin",
        "src/androidHostTest/kotlin",
        "src/iosMain/kotlin",
        "src/iosTest/kotlin",
    )
}

kover {
    currentProject {
        // `koverVerifyApp` (ci.yml) runs in every project that has this variant; the app's own variant
        // cannot merge a KMP Android target, so the shared data and domain code is verified here.
        createVariant("app") { add("android") }
    }
    reports {
        filters {
            includes { packages("com.code7.wordoftheworld.data", "com.code7.wordoftheworld.domain") }
            excludes {
                classes(
                    "*_Impl",
                    "*_Impl\$*",
                    "*\$\$serializer",
                    "*.BuildConfig",
                    "*Dao_Impl*",
                    "*Constructor",
                    "*Constructor\$*",
                )
                annotatedBy("androidx.room.Database")
            }
        }
        variant("app") {
            verify { rule("data+domain line coverage") { minBound(70) } }
        }
    }
}
