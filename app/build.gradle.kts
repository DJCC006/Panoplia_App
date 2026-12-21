plugins {
    alias(libs.plugins.panoplia.android.application)
    alias(libs.plugins.panoplia.android.compose)
    alias(libs.plugins.panoplia.hilt)
}

android {
    namespace = "com.panoplia.app"

    defaultConfig {
        applicationId = "com.panoplia.app"
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Uso personal por APK: se firma con la clave de depuración hasta definir una propia.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.database)
    implementation(projects.core.ui)
    implementation(projects.domain.srs)
    implementation(projects.domain.progression)
    implementation(projects.feature.today)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.room.runtime)
}
