plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.video"
}

dependencies {
    implementation(project(":core:audio"))
    implementation(libs.youtube.player)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
}
