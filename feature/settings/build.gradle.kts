plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.settings"
}

dependencies {
    implementation(project(":core:reminders"))
    implementation(project(":core:audio"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
}
