plugins {
    alias(libs.plugins.panoplia.android.feature)
}

android {
    namespace = "com.panoplia.feature.settings"
}

dependencies {
    implementation(projects.domain.reading)
    implementation(projects.domain.srs)
    implementation(libs.androidx.activity.compose)
}
