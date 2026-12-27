import java.util.Properties
import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val appVersion = Properties().apply { rootProject.file("version.properties").inputStream().use { load(it) } }

// The permanent key, never in the repository. Without it, the release APK gets the debug key: for testing only.
val releaseKey = rootProject.file("signing/coucou.keystore")
val releaseKeyPassword = rootProject.file("signing/keystore.pass")

android {
    namespace = "app.coucou"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.coucou"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersion.getProperty("versionCode").toInt()
        versionName = appVersion.getProperty("versionName")
    }

    signingConfigs {
        if (releaseKey.exists() && releaseKeyPassword.exists()) create("release") {
            storeFile = releaseKey
            storePassword = releaseKeyPassword.readText().trim()
            keyAlias = "coucou"
            keyPassword = storePassword
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // The tests draw the widgets with the real graphics code of Android.
    testOptions.unitTests.isIncludeAndroidResources = true
}

tasks.withType<Test>().configureEach {
    maxHeapSize = "2g"
    testLogging { exceptionFormat = TestExceptionFormat.FULL }
    systemProperty("pictures", layout.buildDirectory.dir("pictures").get().asFile.path)
    // Same copy as in settings.gradle.kts, for the system files of Android that Robolectric fetches by itself.
    systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    implementation("androidx.core:core-ktx:1.19.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
}
