plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.search"
}

dependencies {
    implementation(project(":core:mushaf"))
    implementation(libs.androidx.activity.compose)
}
