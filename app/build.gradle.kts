import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// The letter audios are committed as base64 text in app/audio-src/*.mp3.b64
// (so they can be uploaded and reviewed as text) and decoded into the APK's
// assets at build time as audio/*.mp3. The task is declared before the
// android block so its output can be wired into the assets source set
// below: passing the task itself (instead of a plain build directory)
// gives every consuming AGP task (merge*Assets, generate*LintModel, ...)
// an implicit dependency on it. Pointing srcDir at the raw generated
// directory instead makes Gradle 8 fail the build with "uses this output
// of task ':app:decodeAudio' without declaring an explicit or implicit
// dependency".
val decodeAudio by tasks.registering {
    val srcDir = layout.projectDirectory.dir("audio-src")
    val outRoot = layout.buildDirectory.dir("generated/audioAssets")
    inputs.dir(srcDir)
    // Artwork is an input too, otherwise a cached decodeAudio run from
    // before the artwork existed is restored without assets/art/.
    inputs.dir(layout.projectDirectory.dir("art-src"))
    outputs.dir(outRoot)
    doLast {
        val out = outRoot.get().asFile.resolve("audio")
        out.mkdirs()
        // Canonical location is src/main/assets/audio/*.mp3. A .b64 source is
        // only decoded when that MP3 is not already bundled there, otherwise
        // mergeAssets would fail on the duplicate asset.
        val bundled = layout.projectDirectory.dir("src/main/assets/audio").asFile
        srcDir.asFile.listFiles { f -> f.name.endsWith(".mp3.b64") }?.forEach { f ->
            val name = f.name.removeSuffix(".b64")
            if (!bundled.resolve(name).exists()) {
                out.resolve(name)
                    .writeBytes(Base64.getMimeDecoder().decode(f.readText()))
            }
        }
        // Guild artwork (app/art-src/*.webp.b64) decoded alongside audio
        // into assets/art/*.webp, in this same proven task.
        val artSrc = layout.projectDirectory.dir("art-src").asFile
        val artOut = outRoot.get().asFile.resolve("art")
        artOut.mkdirs()
        val artFiles = artSrc.listFiles { f -> f.name.endsWith(".webp.b64") }
            ?: error("app/art-src not found: guild artwork would be missing")
        check(artFiles.size >= 2) { "guild artwork missing in app/art-src" }
        artFiles.forEach { f ->
            artOut.resolve(f.name.removeSuffix(".b64"))
                .writeBytes(Base64.getMimeDecoder().decode(f.readText()))
        }
    }
}

android {
    namespace = "com.jcalafatbarcelo.kinestemas"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.jcalafatbarcelo.kinestemas"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            // No release signing key is committed. See README ("Play Store").
            isMinifyEnabled = false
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
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    sourceSets {
        getByName("main") {
            // Decoded letter audio; the task reference wires the
            // implicit dependency for merge/lint tasks (see above).
            assets.srcDir(decodeAudio)
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
}


// Fail the build if the guild artwork did not make it into the APK, so a
// cached/generated-assets hiccup cannot silently ship the plain skin.
tasks.matching { it.name == "assembleDebug" || it.name == "bundleRelease" }
    .configureEach {
        doLast {
            val apk = layout.buildDirectory
                .file("outputs/apk/debug/app-debug.apk").get().asFile
            if (apk.exists()) {
                val names = java.util.zip.ZipFile(apk).use { zip ->
                    zip.entries().toList().map { it.name }
                }
                check("assets/art/guild-hero.webp" in names) {
                    "guild artwork missing from APK: $names"
                }
                check("assets/art/dragon-celebration.webp" in names) {
                    "dragon artwork missing from APK"
                }
            }
        }
    }
