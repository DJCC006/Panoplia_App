plugins {
    alias(libs.plugins.panoplia.android.feature)
}

android {
    namespace = "com.panoplia.feature.monkmode"
}

dependencies {
    implementation(projects.domain.monkmode)
    implementation(libs.androidx.activity.compose)
}
