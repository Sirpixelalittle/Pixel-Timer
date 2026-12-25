plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// ─────────────────────────────────────────────────────────────────────────
// Payload builds: timer.c + profile offsets + pixel_main.inc
//   Pixel 8 Pro (husky)        → libtimer_husky.so
//   Pixel 9 series             → libtimer_pixel9.so (PIXEL_PROFILE_PIXEL9)
//   Pixel 10a (stallion)       → libtimer_stallion.so (PIXEL_PROFILE_STALLION)
//   Pixel 10 series            → libtimer_pixel10.so (PIXEL_PROFILE_PIXEL10)
//   Pixel 11 series            → libtimer_pixel11.so (PIXEL_PROFILE_PIXEL11)
//
// The CVE-2026-98260 binaries ship inside the APK and are executed straight
// from nativeLibraryDir (useLegacyPackaging keeps them uncompressed).  Building
// them from Gradle keeps the payloads in lockstep with the app: a plain
// `./gradlew assembleDebug` always produces fresh binaries.  The flags are
// exactly the ones the exploit was verified with; keep them in sync with any
// manual build.
// ─────────────────────────────────────────────────────────────────────────

fun ndkHome(): String? {
    val env = System.getenv("ANDROID_NDK_HOME")
    if (!env.isNullOrBlank()) return env
    val lp = rootProject.file("local.properties")
    val lines = if (lp.exists()) lp.readLines() else emptyList<String>()
    val ndkDirProp = lines.firstOrNull { it.startsWith("ndk.dir=") }
        ?.substringAfter("=")?.trim()
    if (!ndkDirProp.isNullOrBlank()) return ndkDirProp
    val sdkDirProp = lines.firstOrNull { it.startsWith("sdk.dir=") }
        ?.substringAfter("=")?.trim()
    val sdkDirs = listOfNotNull(
        sdkDirProp?.takeIf { it.isNotBlank() },
        System.getenv("ANDROID_SDK_ROOT")?.takeIf { it.isNotBlank() },
        System.getenv("ANDROID_HOME")?.takeIf { it.isNotBlank() },
        System.getProperty("user.home")?.let { "$it/Library/Android/sdk" },
        System.getProperty("user.home")?.let { "$it/Android/Sdk" }
    )
    for (sdkDir in sdkDirs) {
        val best = file("$sdkDir/ndk").listFiles()
            ?.filter { it.isDirectory }
            ?.maxByOrNull { it.name }
        if (best != null) return best.absolutePath
    }
    val home = System.getProperty("user.home")
    return listOf(
        "$home/Projects/susfs/kernel_pixel_6.1/prebuilts/ndk-r23",
        "$home/android-ndk-r27c",
        "$home/Android/Sdk/ndk/27.2.12479018"
    ).firstOrNull { file(it).exists() }
}

fun registerPayloadTask(name: String, out: File, defines: List<String>) =
    tasks.register<Exec>(name) {
        group = "build"
        description = "Builds the $name payload into jniLibs (arm64)"
        val src = file("src/main/cpp/timer.c")
        inputs.files(
            src,
            file("src/main/cpp/offsets.h"),
            file("src/main/cpp/offsets_pixel9.h"),
            file("src/main/cpp/offsets_stallion.h"),
            file("src/main/cpp/offsets_pixel10.h"),
            file("src/main/cpp/offsets_pixel11.h"),
            file("src/main/cpp/pixel_main.inc")
        )
        outputs.file(out)
        doFirst {
            val ndk = ndkHome()
                ?: throw GradleException(
                    "NDK not found — set ANDROID_NDK_HOME or ndk.dir in local.properties"
                )
            val osName = System.getProperty("os.name")
            val windows = osName.startsWith("Windows")
            val host = when {
                windows -> "windows-x86_64"
                osName.startsWith("Mac") || osName.startsWith("Darwin") -> "darwin-x86_64"
                else -> "linux-x86_64"
            }
            val cc = "$ndk/toolchains/llvm/prebuilt/$host/bin/aarch64-linux-android31-clang" +
                if (windows) ".cmd" else ""
            if (!file(cc).exists()) throw GradleException("clang not found: $cc")
            out.parentFile.mkdirs()
            logger.lifecycle("payload: $src -> $out")
            val args = defines + listOf(
                "-O2", "-std=gnu11", "-static",
                "-Wall", "-Wextra", "-Wno-unused-parameter",
                "-ffunction-sections", "-fdata-sections", "-Wl,--gc-sections",
                src.absolutePath, "-o", out.absolutePath
            )
            if (windows)
                commandLine(listOf("cmd", "/c", cc) + args)
            else
                commandLine(listOf(cc) + args)
        }
    }

val payloadDir = file("src/main/jniLibs/arm64-v8a")
val buildPayloadHusky = registerPayloadTask(
    "buildPayloadHusky",
    File(payloadDir, "libtimer_husky.so"),
    emptyList()
)
val buildPayloadPixel9 = registerPayloadTask(
    "buildPayloadPixel9",
    File(payloadDir, "libtimer_pixel9.so"),
    listOf("-DPIXEL_PROFILE_PIXEL9")
)
val buildPayloadStallion = registerPayloadTask(
    "buildPayloadStallion",
    File(payloadDir, "libtimer_stallion.so"),
    listOf("-DPIXEL_PROFILE_STALLION")
)
val buildPayloadPixel10 = registerPayloadTask(
    "buildPayloadPixel10",
    File(payloadDir, "libtimer_pixel10.so"),
    listOf("-DPIXEL_PROFILE_PIXEL10")
)
val buildPayloadPixel11 = registerPayloadTask(
    "buildPayloadPixel11",
    File(payloadDir, "libtimer_pixel11.so"),
    listOf("-DPIXEL_PROFILE_PIXEL11")
)
val buildPayload by tasks.registering {
    group = "build"
    description = "Builds all timer exploit payloads into jniLibs (arm64)"
    dependsOn(
        buildPayloadHusky, buildPayloadPixel9, buildPayloadStallion,
        buildPayloadPixel10, buildPayloadPixel11
    )
}

android {
    namespace = "com.roottimer.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.pixeltimer.app"
        minSdk = 31
        targetSdk = 34
        versionCode = 6
        versionName = "1.5"
    }

    buildTypes {
        val releaseKs = rootProject.file("app/keystore/release.jks")
        signingConfigs {
            if (releaseKs.exists()) {
                create("release") {
                    storeFile = releaseKs
                    storePassword = "samtimer"
                    keyAlias = "samtimer"
                    keyPassword = "samtimer"
                }
            }
        }
        release {
            isMinifyEnabled = false
            signingConfig = if (releaseKs.exists())
                signingConfigs.getByName("release")
            else
                signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        aidl = true
        compose = true
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    val shizukuVersion = "13.1.5"
    implementation("dev.rikka.shizuku:api:$shizukuVersion")
    implementation("dev.rikka.shizuku:provider:$shizukuVersion")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

// The payload must exist before anything packages jniLibs.
tasks.named("preBuild") { dependsOn(buildPayload) }

// clean deletes build outputs; the generated payloads live in jniLibs.
tasks.named<Delete>("clean") {
    delete(files(
        file("src/main/jniLibs/arm64-v8a/libtimer.so"),
        file("src/main/jniLibs/arm64-v8a/libtimer_husky.so"),
        file("src/main/jniLibs/arm64-v8a/libtimer_pixel9.so"),
        file("src/main/jniLibs/arm64-v8a/libtimer_tegu.so"),
        file("src/main/jniLibs/arm64-v8a/libtimer_stallion.so"),
        file("src/main/jniLibs/arm64-v8a/libtimer_pixel10.so"),
        file("src/main/jniLibs/arm64-v8a/libtimer_pixel11.so")
    ))
}
