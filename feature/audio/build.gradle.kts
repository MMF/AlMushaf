plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.audio"
}

dependencies {
    implementation(project(":core:audio"))
    implementation(project(":core:mushaf"))
    implementation(libs.media3.cast)
    implementation(libs.androidx.activity.compose)
}
