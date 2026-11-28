plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.tajweed"
}

dependencies {
    implementation(project(":core:mushaf"))
    implementation(project(":core:audio"))
}
