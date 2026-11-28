import java.util.Properties

plugins {
    alias(libs.plugins.almushaf.android.library)
    alias(libs.plugins.almushaf.hilt)
    alias(libs.plugins.kotlin.serialization)
}

// The YouTube Data API key never enters the repository: it is read at build time from
// local.properties (almushaf.youtubeApiKey=...), a -P property, or the environment.
val youtubeApiKey: String = run {
    val local = Properties().apply {
        val f = rootProject.file("local.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    (local.getProperty("almushaf.youtubeApiKey")
        ?: providers.gradleProperty("almushaf.youtubeApiKey").orNull
        ?: providers.environmentVariable("ALMUSHAF_YOUTUBE_API_KEY").orNull
        ?: "").trim()
}

android {
    namespace = "com.mfouad.almushaf.core.data"
    buildFeatures { buildConfig = true }
    defaultConfig {
        buildConfigField("String", "YOUTUBE_API_KEY", "\"$youtubeApiKey\"")
    }
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:database"))
    implementation(libs.room.runtime)
    api(project(":core:datastore"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.room.ktx)
    androidTestImplementation(project(":core:database"))
}
