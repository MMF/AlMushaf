plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.onboarding"
}

dependencies {
    implementation(project(":core:reminders"))
    implementation(project(":core:audio"))
    implementation(project(":core:mushaf"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
}
