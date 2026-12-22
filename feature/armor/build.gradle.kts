plugins {
    alias(libs.plugins.panoplia.android.feature)
}

android {
    namespace = "com.panoplia.feature.armor"
}

dependencies {
    implementation(projects.domain.progression)
}
