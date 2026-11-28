plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.index"
}

dependencies {
    implementation(project(":core:mushaf"))
}
