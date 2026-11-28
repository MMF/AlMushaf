plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.tafsir"
}

dependencies {
    implementation(project(":core:mushaf"))
}
