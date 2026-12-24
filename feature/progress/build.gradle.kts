plugins {
    alias(libs.plugins.panoplia.android.feature)
}

android {
    namespace = "com.panoplia.feature.progress"
}

dependencies {
    implementation(projects.domain.srs)
    implementation(projects.domain.progression)
}
