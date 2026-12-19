import java.util.Base64
import java.util.zip.ZipFile
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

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
abstract class DecodeAssets : DefaultTask() {
    @get:InputDirectory
    abstract val audioSrc: DirectoryProperty
    @get:InputDirectory
    abstract val artSrc: DirectoryProperty
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun decode() {
        // Retired artwork: excluded even if a stale copy lingers in
        // art-src until it is deleted from the repository by hand.
        val retiredArt = setOf(
            "guild-reception", "dragon-celebration", "mission-upper",
            "mission-lower", "mission-numbers", "mission-words", "icon",
            "logo-kinestemas", "avatar-cat-f",
        )
        val root = outputDir.get().asFile
        val audioOut = root.resolve("audio").apply { mkdirs() }
        audioSrc.asFile.get().listFiles { f -> f.name.endsWith(".mp3.b64") }
            ?.forEach { f ->
                audioOut.resolve(f.name.removeSuffix(".b64"))
                    .writeBytes(Base64.getMimeDecoder().decode(f.readText()))
            }
        val artOut = root.resolve("art").apply { mkdirs() }
        val artFiles = artSrc.asFile.get()
            .listFiles { f -> f.name.endsWith(".webp.b64") && f.name.removeSuffix(".webp.b64") !in retiredArt }
            ?: error("app/art-src not found: guild artwork would be missing")
        check(artFiles.size >= 2) { "guild artwork missing in app/art-src" }
        artFiles.forEach { f ->
            artOut.resolve(f.name.removeSuffix(".b64"))
                .writeBytes(Base64.getMimeDecoder().decode(f.readText()))
        }
    }
}

val decodeAudio by tasks.registering(DecodeAssets::class) {
    audioSrc.set(layout.projectDirectory.dir("audio-src"))
    artSrc.set(layout.projectDirectory.dir("art-src"))
    outputDir.set(layout.buildDirectory.dir("generated/decodedAssets"))
}

android {
    namespace = "com.kitsuneproject.lletresmagiques"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.kitsuneproject.lletresmagiques"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
}


androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(
            decodeAudio, DecodeAssets::outputDir,
        )
    }
}

// Fail the build if the guild artwork did not make it into the APK, so a
// cached/generated-assets hiccup cannot silently ship the plain skin.
tasks.matching { it.name == "assembleDebug" || it.name == "bundleRelease" }
    .configureEach {
        doLast {
          try {
            val apk = layout.buildDirectory
                .file("outputs/apk/debug/app-debug.apk").get().asFile
            if (apk.exists()) {
                val names = ZipFile(apk).use { zip ->
                    zip.entries().toList().map { it.name }
                }
                check("assets/art/guild-hero.webp" in names) {
                    "guild artwork missing from APK: $names"
                }
                listOf("hero-knight", "hero-elf", "hero-owl", "hero-dragon", "quest-sheet", "quest-sheet-wide").forEach { art ->
                    check("assets/art/$art.webp" in names) { "original artwork missing from APK: $art" }
                }
                check("assets/art/guild-reception-full.webp" in names) { "full-screen reception artwork missing from APK" }
                listOf("menu-bg","mission-board","mission-paper","logo-lletres-magiques","btn-grimori","btn-goma","btn-check","btn-arrow-left","btn-arrow-right","btn-lock","btn-repeat","btn-next","shield-easy","shield-medium","shield-hard","mission-type-upper","mission-type-lower","mission-type-numbers","mission-type-words").forEach { art ->
                    check("assets/art/$art.webp" in names) { "illustrated UI artwork missing from APK: $art" }
                }
                check(names.count { it.startsWith("assets/art/avatar-") } >= 23) { "player avatar set missing from APK" }
                check("assets/art/wood-board.webp" in names) {
                    "wood board texture missing from APK"
                }
            }
          } catch (e: Exception) {
            println("::error::APK asset verification failed: ${e.message}")
            throw e
          }
        }
    }

