plugins {
    alias(libs.plugins.almushaf.android.library)
    alias(libs.plugins.almushaf.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.mfouad.almushaf.core.audio"
    buildFeatures { buildConfig = true }
    defaultConfig {
        // The Cast receiver id is configuration, not code: set almushaf.castAppId in gradle.properties.
        val castAppId = (project.findProperty("almushaf.castAppId") as String?).orEmpty().trim()
        buildConfigField("String", "CAST_APP_ID", "\"$castAppId\"")
    }
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:data"))
    implementation(project(":core:database"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.media3.cast)
    implementation(libs.okhttp)
    implementation(libs.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.room.ktx)
    androidTestImplementation(libs.work.testing)
    androidTestImplementation(project(":core:datastore"))
}
