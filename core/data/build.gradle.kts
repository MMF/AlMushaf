plugins {
    alias(libs.plugins.almushaf.android.library)
    alias(libs.plugins.almushaf.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.mfouad.almushaf.core.data"
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:database"))
    implementation(libs.room.runtime)
    api(project(":core:datastore"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.room.ktx)
    androidTestImplementation(project(":core:database"))
}
