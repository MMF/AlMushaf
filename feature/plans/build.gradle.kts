plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.plans"
}

dependencies {
    implementation(project(":core:audio"))
    implementation(project(":core:reminders"))
    implementation(libs.androidx.core.ktx)
}
