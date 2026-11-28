plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.audio"
}

dependencies {
    implementation(project(":core:audio"))
    implementation(libs.androidx.activity.compose)
}
