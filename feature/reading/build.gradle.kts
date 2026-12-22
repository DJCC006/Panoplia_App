plugins {
    alias(libs.plugins.panoplia.android.feature)
}

android {
    namespace = "com.panoplia.feature.reading"
}

dependencies {
    implementation(projects.domain.reading)
    implementation(projects.domain.monkmode)
}
