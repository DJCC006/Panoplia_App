plugins {
    alias(libs.plugins.panoplia.android.library)
    alias(libs.plugins.panoplia.android.room)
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

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
