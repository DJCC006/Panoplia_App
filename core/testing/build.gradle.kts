plugins {
    alias(libs.plugins.panoplia.jvm.library)
}

// Dobles de prueba compartidos por las pruebas de las features (solo testImplementation).
dependencies {
    api(projects.core.model)
    api(projects.core.common)
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
}
