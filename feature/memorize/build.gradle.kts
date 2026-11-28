plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.memorize"
}

dependencies {
    implementation(project(":core:mushaf"))
    implementation(project(":core:audio"))
}
