import java.util.Properties

plugins {
    alias(libs.plugins.almushaf.android.application)
    alias(libs.plugins.almushaf.android.compose)
    alias(libs.plugins.almushaf.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.mfouad.almushaf"

    defaultConfig {
        // The Play listing this app updates: the id of the old Xamarin app (versionCode 4), with
        // its capitals. The code keeps its own namespace and packages.
        applicationId = "com.Quran.Tajweed"
        // 5 went to the internal test; 6 added both languages to every install. From 7 on the
        // two go together, a whole number each release (7 / "7.0", 8 / "8.0"): docs/release-checklist.md.
        versionCode = 7
        versionName = "7.0"
    }

    androidResources {
        localeFilters += listOf("en", "ar")
        generateLocaleConfig = true
    }

    // Every install gets both languages. By default Play installs only the strings for the
    // phone's own languages, so on an English phone the app's default, Arabic, had no strings
    // and fell back to English (with the Arabic layout and digits). Both together are small.
    bundle {
        language {
            enableSplit = false
        }
    }

    // Release signing with the Play upload key (keystore/upload.keystore). Its alias and passwords
    // are read from keystore.properties in the project root (storeFile, storePassword, keyAlias,
    // keyPassword); both the keystore folder and that file are ignored by git, and no password
    // is written in this file. Without a complete keystore.properties the release APK is signed
    // with the debug key for testing, and the Play bundle refuses to build (see below).
    val keystoreFile = rootProject.file("keystore.properties")
    val keystore = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) } }
    val uploadKeyReady = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
        .all { !keystore.getProperty(it).isNullOrBlank() } &&
        rootProject.file(keystore.getProperty("storeFile")).isFile
    signingConfigs {
        if (uploadKeyReady) {
            create("release") {
                storeFile = rootProject.file(keystore.getProperty("storeFile"))
                storePassword = keystore.getProperty("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = keystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName(if (uploadKeyReady) "release" else "debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

// A bundle for Play must carry the upload key: never let one be built with the debug key.
// Checked when the task graph is ready, before anything runs: the bundle is packaged and
// signed by tasks that run before bundleRelease itself.
val uploadKeyConfigured = android.signingConfigs.findByName("release") != null
gradle.taskGraph.whenReady {
    if (!uploadKeyConfigured && allTasks.any { it.project == project && it.name.startsWith("bundle") && it.name.contains("Release") }) {
        throw GradleException(
            "keystore.properties is missing or incomplete: fill in storePassword and keyPassword " +
                "for keystore/upload.keystore before building the Play bundle.",
        )
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:data"))
    implementation(project(":core:database"))
    implementation(project(":core:mushaf"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:home"))
    implementation(project(":feature:reader"))
    implementation(project(":feature:index"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:audio"))
    implementation(project(":feature:search"))
    implementation(project(":feature:tafsir"))
    implementation(project(":feature:wordtools"))
    implementation(project(":feature:khatmah"))
    implementation(project(":feature:memorize"))
    implementation(project(":feature:reminders"))
    implementation(project(":feature:tajweed"))
    implementation(project(":feature:plans"))
    implementation(project(":feature:stats"))
    implementation(project(":core:reminders"))
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)
    implementation(project(":core:audio"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.navigation.compose)
    implementation(libs.androidx.hilt.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.truth)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(project(":core:datastore"))
    androidTestImplementation(libs.media3.session)
    androidTestImplementation(libs.kotlinx.coroutines.guava)
}
