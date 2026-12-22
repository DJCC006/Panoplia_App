plugins {
    alias(libs.plugins.panoplia.android.feature)
}

android {
    namespace = "com.panoplia.feature.prayer"
}

dependencies {
    implementation(projects.domain.monkmode)
}
