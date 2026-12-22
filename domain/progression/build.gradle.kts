plugins {
    alias(libs.plugins.panoplia.jvm.library)
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
    implementation(libs.javax.inject)
}
