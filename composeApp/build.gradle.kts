import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ktlint)
}

// Kotlin coding conventions, enforced: `./gradlew ktlintCheck` (CI) / `./gradlew ktlintFormat` (fix).
// Rules come from /.editorconfig.
ktlint {
    version.set("1.4.1")
    filter {
        exclude { it.file.path.contains("generated") || it.file.path.contains("${File.separator}build${File.separator}") }
    }
}

// One version for every platform, set in gradle.properties.
val appVersion = providers.gradleProperty("snakechase.version").get()
val appVersionCode = providers.gradleProperty("snakechase.versionCode").get().toInt()

// The shared code reads the version from a generated constant, so the menu and About box show the
// same number on Android, desktop, web and iOS without any platform code.
val generateAppVersion by tasks.registering {
    val outDir = layout.buildDirectory.dir("generated/appVersion/kotlin")
    val version = appVersion
    inputs.property("version", version)
    outputs.dir(outDir)
    doLast {
        val file = outDir.get().file("com/snakechase/app/config/AppVersion.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package com.snakechase.app.config
            |
            |/** Generated from gradle.properties (snakechase.version). Do not edit. */
            |object AppVersion {
            |    const val NAME: String = "$version"
            |}
            |
            """.trimMargin(),
        )
    }
}

kotlin {
    androidTarget {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    jvm("desktop")

    // Web: Compose for Kotlin/Wasm. The browser plays online (Firebase) rooms, quick match and
    // ghost duels with the same shared code as the phone and desktop apps.
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        moduleName = "composeApp"
        browser {
            commonWebpackConfig {
                outputFileName = "composeApp.js"
            }
        }
        binaries.executable()
    }

    // Extends the default hierarchy with a source set shared by the two JVM-based
    // targets, so code that needs java.net (the embedded duel server) is written once.
    // Resulting tree: commonMain → { jvmAndAndroidMain → {androidMain, desktopMain}, iosMain → ios*, wasmJsMain }
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("jvmAndAndroid") {
                withAndroidTarget()
                withJvm()
            }
        }
    }

    sourceSets {
        val desktopMain by getting

        commonMain {
            kotlin.srcDir(generateAppVersion)
        }

        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)

            // Serialization & DateTime
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)

            // Koin Dependency Injection
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            // Ktor Client
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.websockets)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.json)

            // Multiplatform Settings
            implementation(libs.multiplatform.settings)
            implementation(libs.multiplatform.settings.coroutines)

            // Lifecycle
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtime.compose)
        }

        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.ktor.client.okhttp)
        }

        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.ktor.client.java)
            // MP3 decoding for Java Sound (desktop plays the same audio files as the other platforms).
            implementation(libs.mp3spi)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }

        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.multiplatform.settings.test)
        }

        // Headless Compose UI tests: drive the real screens with clicks and typing.
        val desktopTest by getting {
            dependencies {
                implementation(compose.desktop.uiTestJUnit4)
                implementation(compose.desktop.currentOs)
            }
        }
    }
}

android {
    namespace = "com.snakechase.app"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.snakechase.app"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = appVersionCode
        versionName = appVersion
    }

    // Release signing: the key lives in the git-ignored keystore.properties + .jks at the repo root.
    // Without them (CI, other machines) the release build is simply left unsigned.
    val keystoreFile = rootProject.file("keystore.properties")
    if (keystoreFile.exists()) {
        val keys = Properties().apply { keystoreFile.inputStream().use { load(it) } }
        signingConfigs.create("release") {
            storeFile = rootProject.file(keys.getProperty("storeFile"))
            storePassword = keys.getProperty("storePassword")
            keyAlias = keys.getProperty("keyAlias")
            keyPassword = keys.getProperty("keyPassword")
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

compose.desktop {
    application {
        mainClass = "com.snakechase.app.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "Snake Chase"
            packageVersion = appVersion
            description = "Snake Chase: you're the food. Outrun snakes that read your moves."
            copyright = "© 2026 Hamdan Salifu Polibu"
            vendor = "Hamdan Salifu Polibu"
            // Ship the whole Java runtime. The trimmed default left out modules the app needs at run
            // time (java.net.http for Ktor's Java engine, java.prefs for saved settings), which only
            // showed up as a crash in the installed app, never in `run` or the tests.
            includeAllModules = true

            windows {
                iconFile.set(project.file("icons/snakechase.ico"))
                menuGroup = "Snake Chase"
                upgradeUuid = "8A2B3C4D-5E6F-7081-92A3-B4C5D6E7F801"
                dirChooser = true
                // Installs for the current user: no administrator prompt for a judge trying it out.
                perUserInstall = true
                shortcut = true
                menu = true
            }
            macOS {
                iconFile.set(project.file("icons/snakechase.icns"))
                bundleID = "com.snakechase.app"
            }
            linux {
                iconFile.set(project.file("icons/snakechase.png"))
                shortcut = true
            }
        }
    }
}
