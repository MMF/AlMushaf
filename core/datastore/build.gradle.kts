plugins {
    alias(libs.plugins.almushaf.android.library)
    alias(libs.plugins.almushaf.hilt)
}

android {
    namespace = "com.mfouad.almushaf.core.datastore"
}

dependencies {
    implementation(project(":core:model"))
    api(libs.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
}
