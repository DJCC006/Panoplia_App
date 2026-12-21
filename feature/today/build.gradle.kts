plugins {
    alias(libs.plugins.panoplia.android.feature)
}

android {
    namespace = "com.panoplia.feature.today"
}

dependencies {
    implementation(projects.domain.progression)
    implementation(projects.domain.srs)
}
