plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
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
            // Decoded letter audio (see decodeAudio below).
            assets.srcDir(layout.buildDirectory.dir("generated/audioAssets"))
        }
    }
}

// The letter audios are committed as base64 text in app/audio-src/*.mp3.b64
// (so they can be uploaded and reviewed as text) and decoded into the APK's
// assets at build time as audio/*.mp3.
val decodeAudio by tasks.registering {
    val srcDir = layout.projectDirectory.dir("audio-src")
    val outDir = layout.buildDirectory.dir("generated/audioAssets/audio")
    inputs.dir(srcDir)
    outputs.dir(outDir)
    doLast {
        val out = outDir.get().asFile
        out.mkdirs()
        // Canonical location is src/main/assets/audio/*.mp3. A .b64 source is
        // only decoded when that MP3 is not already bundled there, otherwise
        // mergeAssets would fail on the duplicate asset.
        val bundled = layout.projectDirectory.dir("src/main/assets/audio").asFile
        srcDir.asFile.listFiles { f -> f.name.endsWith(".mp3.b64") }?.forEach { f ->
            val name = f.name.removeSuffix(".b64")
            if (!bundled.resolve(name).exists()) {
                out.resolve(name)
                    .writeBytes(java.util.Base64.getMimeDecoder().decode(f.readText()))
            }
        }
    }
}
tasks.named("preBuild") { dependsOn(decodeAudio) }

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
