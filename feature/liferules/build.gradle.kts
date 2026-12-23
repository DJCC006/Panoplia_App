plugins {
    alias(libs.plugins.panoplia.android.feature)
}

android {
    namespace = "com.panoplia.feature.liferules"
}

dependencies {
    implementation(projects.domain.progression)
}
