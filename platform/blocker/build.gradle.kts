plugins {
    alias(libs.plugins.panoplia.android.library)
    alias(libs.plugins.panoplia.hilt)
}

android {
    namespace = "com.panoplia.platform.blocker"
}

dependencies {
    // Implementa BlockerController (:core:model). Solo :app la enlaza. Las decisiones están en :domain:monkmode.
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.domain.monkmode)
    implementation(libs.androidx.core.ktx)
}
