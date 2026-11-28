plugins {
    alias(libs.plugins.almushaf.android.library)
    alias(libs.plugins.almushaf.android.compose)
    alias(libs.plugins.almushaf.hilt)
}

android {
    namespace = "com.mfouad.almushaf.core.mushaf"
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:designsystem"))
    implementation(libs.androidx.core.ktx)
    androidTestImplementation(project(":core:data"))
    androidTestImplementation(project(":core:database"))
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
