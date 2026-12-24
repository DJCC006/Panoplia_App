plugins {
    alias(libs.plugins.panoplia.android.library)
    alias(libs.plugins.panoplia.android.compose)
}

android {
    namespace = "com.panoplia.core.ui"
}

dependencies {
    // Íconos de trazo del sistema de diseño (escudo, libro, luna…), expuestos solo por PanopliaIcons.
    implementation(libs.androidx.compose.material.icons.extended)
}
