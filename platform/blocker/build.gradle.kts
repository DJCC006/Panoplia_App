plugins {
    alias(libs.plugins.panoplia.android.library)
}

android {
    namespace = "com.panoplia.platform.blocker"
}

dependencies {
    // Implementa interfaces de :core:model (BlockerController). Solo :app la enlaza.
    implementation(projects.core.model)
}
