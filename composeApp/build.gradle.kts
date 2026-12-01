import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun readLocalOrEnv(key: String, fallback: String): String =
    localProperties.getProperty(key)?.takeIf { it.isNotBlank() }
        ?: System.getenv(key)?.takeIf { it.isNotBlank() }
        ?: fallback

val supabaseUrl = readLocalOrEnv("SUPABASE_URL", "https://your-project-ref.supabase.co")
val supabaseAnonKey = readLocalOrEnv("SUPABASE_ANON_KEY", "your-supabase-anon-key")

fun escapeBuildConfigString(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

val buildNumber = System.getenv("BUILD_NUMBER")?.toIntOrNull()?.takeIf { it > 0 } ?: 1
val mobileVersionCode = buildNumber * 10 + 1
val versionPrefix = project.findProperty("app.versionPrefix")?.toString()?.takeIf { it.isNotBlank() } ?: "1.0"
val appVersionName = "$versionPrefix.$buildNumber"
val appGitSha = System.getenv("GIT_SHA")?.trim()?.takeIf { it.isNotBlank() }?.take(7) ?: "local"

val generatedAppBuildInfoDir = layout.buildDirectory.dir("generated/kinhearth/commonMain")

val generateAppBuildInfo = tasks.register("generateAppBuildInfo") {
    val outputDir = generatedAppBuildInfoDir
    val versionNameLiteral = escapeBuildConfigString(appVersionName)
    val gitShaLiteral = escapeBuildConfigString(appGitSha)
    val buildNumberValue = buildNumber
    inputs.property("versionName", versionNameLiteral)
    inputs.property("buildNumber", buildNumberValue)
    inputs.property("gitSha", gitShaLiteral)
    outputs.dir(outputDir)

    doLast {
        val targetFile = outputDir.get().file("com/aimfirststudios/walkrpg/config/AppBuildInfo.kt").asFile
        targetFile.parentFile.mkdirs()
        targetFile.writeText(
            """
            package com.aimfirststudios.walkrpg.config

            object AppBuildInfo {
                const val VERSION_NAME: String = $versionNameLiteral
                const val BUILD_NUMBER: Int = $buildNumberValue
                const val GIT_SHA: String = $gitShaLiteral
            }
            """.trimIndent() + "\n"
        )
    }
}

val generatedWasmConfigDir = layout.buildDirectory.dir("generated/wasmConfig/kotlin")

val generateWasmAppSecrets = tasks.register("generateWasmAppSecrets") {
    val outputDir = generatedWasmConfigDir
    val urlLiteral = escapeBuildConfigString(supabaseUrl)
    val keyLiteral = escapeBuildConfigString(supabaseAnonKey)
    inputs.property("supabaseUrl", urlLiteral)
    inputs.property("supabaseAnonKey", keyLiteral)
    outputs.dir(outputDir)

    doLast {
        val targetFile = outputDir.get().file("com/aimfirststudios/walkrpg/config/WasmAppSecrets.kt").asFile
        targetFile.parentFile.mkdirs()
        targetFile.writeText(
            """
            package com.aimfirststudios.walkrpg.config

            internal object WasmAppSecrets {
                const val SUPABASE_URL: String = $urlLiteral
                const val SUPABASE_ANON_KEY: String = $keyLiteral
            }
            """.trimIndent() + "\n"
        )
    }
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName.set("composeApp")
        browser {
            val rootDirPath = project.rootDir.path
            val projectDirPath = project.projectDir.path
            commonWebpackConfig {
                outputFileName = "composeApp.js"
                devServer = (devServer ?: KotlinWebpackConfig.DevServer()).apply {
                    static = (static ?: mutableListOf()).apply {
                        add(rootDirPath)
                        add(projectDirPath)
                    }
                }
            }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain.configure {
            kotlin.srcDir(generateAppBuildInfo.map { generatedAppBuildInfoDir })
        }
        commonMain.dependencies {
            implementation(projects.wearContract)

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.ui.tooling.preview)

            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)

            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)
            implementation(libs.supabase.postgrest)
            implementation(libs.supabase.realtime)
        }

        androidMain.dependencies {
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.fragment)
            implementation(libs.androidx.health.connect.client)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.kotlinx.coroutines.play.services)
            implementation(libs.play.services.wearable)
            implementation(libs.ktor.client.okhttp)
        }

        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.kotlinx.coroutines.swing)
                implementation(libs.ktor.client.okhttp)
            }
        }

        val wasmJsMain by getting {
            kotlin.srcDir(generateWasmAppSecrets.map { generatedWasmConfigDir })
            dependencies {
                implementation(libs.ktor.client.js)
            }
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.kinhearth.generated.resources"
}

compose.desktop {
    application {
        mainClass = "com.aimfirststudios.walkrpg.MainKt"
        jvmArgs += listOf(
            "-DSUPABASE_URL=$supabaseUrl",
            "-DSUPABASE_ANON_KEY=$supabaseAnonKey",
        )

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "Kinhearth"
            packageVersion = appVersionName

            macOS {
                iconFile.set(project.file("src/desktopMain/resources/icon.icns"))
            }
            windows {
                iconFile.set(project.file("src/desktopMain/resources/icon.ico"))
            }
            linux {
                iconFile.set(project.file("src/desktopMain/resources/icon.png"))
            }
        }
    }
}

tasks.withType<JavaExec>().configureEach {
    if (name == "desktopRun") {
        mainClass.convention("com.aimfirststudios.walkrpg.MainKt")
        jvmArgs(
            "-DSUPABASE_URL=$supabaseUrl",
            "-DSUPABASE_ANON_KEY=$supabaseAnonKey",
        )
    }
}

android {
    namespace = "com.aimfirststudios.walkrpg"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.aimfirststudios.kinhearth"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = mobileVersionCode
        versionName = appVersionName

        buildConfigField("String", "SUPABASE_URL", escapeBuildConfigString(supabaseUrl))
        buildConfigField("String", "SUPABASE_ANON_KEY", escapeBuildConfigString(supabaseAnonKey))
    }

    val releaseKeystorePath = System.getenv("KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
    val releaseKeystorePassword = System.getenv("KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
    val releaseKeyAlias = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
    val releaseKeyPassword = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() }

    signingConfigs {
        if (
            releaseKeystorePath != null &&
            releaseKeystorePassword != null &&
            releaseKeyAlias != null &&
            releaseKeyPassword != null
        ) {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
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
                ?: signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    debugImplementation(libs.compose.ui.tooling)
}

tasks.matching { it.name == "compileKotlinMetadata" || it.name == "preBuild" }.configureEach {
    dependsOn(generateAppBuildInfo)
}

configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "androidx.lifecycle" && requested.version?.startsWith("2.11.") == true) {
            useVersion("2.9.4")
        }
        if (requested.group == "org.jetbrains.androidx.lifecycle" && requested.version?.startsWith("2.11.") == true) {
            useVersion("2.9.6")
        }
    }
}
