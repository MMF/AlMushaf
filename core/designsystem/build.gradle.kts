plugins {
    alias(libs.plugins.almushaf.android.library)
    alias(libs.plugins.almushaf.android.compose)
}

android {
    namespace = "com.mfouad.almushaf.core.designsystem"
}

dependencies {
    implementation(project(":core:model"))
    implementation(libs.androidx.core.ktx)
}
