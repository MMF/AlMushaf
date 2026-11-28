plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.wordtools"
}

dependencies {
    implementation(project(":core:mushaf"))
    androidTestImplementation(project(":core:database"))
    androidTestImplementation(libs.room.ktx)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
