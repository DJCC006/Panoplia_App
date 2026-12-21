plugins {
    alias(libs.plugins.panoplia.android.feature)
}

android {
    namespace = "com.panoplia.feature.memorization"
}

dependencies {
    implementation(projects.domain.srs)
}
