plugins {
    alias(libs.plugins.almushaf.android.library)
    alias(libs.plugins.almushaf.hilt)
}

android {
    namespace = "com.mfouad.almushaf.core.reminders"
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:data"))
    implementation(project(":core:database"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.room.ktx)
}
