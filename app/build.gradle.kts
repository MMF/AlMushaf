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
        applicationId = "com.mfouad.almushaf"
        versionCode = 2
        versionName = "0.1.0"
    }

    androidResources {
        localeFilters += listOf("en", "ar")
        generateLocaleConfig = true
    }

    // Release signing: put keystore.properties (ignored by git) in the project root with
    // storeFile, storePassword, keyAlias and keyPassword. Without it the release build is signed
    // with the debug key, which is fine for testing but cannot be uploaded to a store.
    val keystoreFile = rootProject.file("keystore.properties")
    val keystore = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) } }
    signingConfigs {
        if (keystoreFile.exists()) {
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
            signingConfig = signingConfigs.getByName(if (keystoreFile.exists()) "release" else "debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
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
