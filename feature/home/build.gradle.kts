plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.home"
}

dependencies {
    implementation(project(":core:mushaf"))
}
