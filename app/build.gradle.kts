plugins {
    alias(libs.plugins.panoplia.android.application)
    alias(libs.plugins.panoplia.android.compose)
    alias(libs.plugins.panoplia.hilt)
}

android {
    namespace = "com.panoplia.app"

    defaultConfig {
        applicationId = "com.panoplia.app"
        versionCode = 10
        versionName = "0.10.0"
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
    implementation(projects.domain.reading)
    implementation(projects.domain.monkmode)
    implementation(projects.feature.today)
    implementation(projects.feature.reading)
    implementation(projects.feature.memorization)
    implementation(projects.feature.settings)
    implementation(projects.feature.prayer)
    implementation(projects.feature.monkmode)
    implementation(projects.feature.armor)
    implementation(projects.feature.liferules)
    implementation(projects.feature.progress)
    implementation(projects.platform.blocker)
    implementation(projects.platform.notifications)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.room.runtime)

    testImplementation(projects.core.testing)
}
