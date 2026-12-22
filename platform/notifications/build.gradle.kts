plugins {
    alias(libs.plugins.panoplia.android.library)
    alias(libs.plugins.panoplia.hilt)
}

android {
    namespace = "com.panoplia.platform.notifications"
}

dependencies {
    // Solo :app la conoce. Lee los datos por las interfaces de :core:model.
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(libs.androidx.core.ktx)

    testImplementation(projects.core.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
