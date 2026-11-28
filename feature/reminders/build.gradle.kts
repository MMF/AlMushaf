plugins {
    alias(libs.plugins.almushaf.android.feature)
}

android {
    namespace = "com.mfouad.almushaf.feature.reminders"
}

dependencies {
    implementation(project(":core:reminders"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
}
