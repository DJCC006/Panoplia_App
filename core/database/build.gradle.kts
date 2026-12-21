plugins {
    alias(libs.plugins.panoplia.android.library)
    alias(libs.plugins.panoplia.android.room)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.panoplia.core.database"
    sourceSets {
        // Los esquemas exportados se usan en las pruebas de migración.
        getByName("test").assets.srcDir("$projectDir/schemas")
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(libs.javax.inject)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}

// Los assets de prueba incluyen los esquemas que exporta KSP: copiar después de generarlos.
tasks.configureEach {
    if (name.matches(Regex("merge\\w*UnitTestAssets"))) {
        val variant = name.removePrefix("merge").removeSuffix("UnitTestAssets")
        dependsOn("ksp${variant}Kotlin")
    }
}
