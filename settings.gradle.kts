pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Panoplia"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

// Módulos Kotlin puros: siempre se incluyen (dominio y pruebas de arquitectura).
include(
    ":core:model",
    ":core:common",
    ":core:testing",
    ":domain:srs",
    ":domain:progression",
    ":domain:reading",
    ":domain:monkmode",
    ":tests:architecture",
)

// Módulos Android: requieren el Android SDK. Si no hay SDK (por ejemplo, en una
// máquina solo con JDK), se omiten para que el dominio pueda compilarse y probarse.
// Ver docs/decisions.md (D-004).
val localProperties = java.util.Properties().apply {
    val file = File(settingsDir, "local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val hasAndroidSdk = localProperties.getProperty("sdk.dir") != null ||
    System.getenv("ANDROID_HOME") != null ||
    System.getenv("ANDROID_SDK_ROOT") != null

if (hasAndroidSdk) {
    include(
        ":app",
        ":core:database",
        ":core:ui",
        ":feature:today",
        ":feature:reading",
        ":feature:memorization",
        ":feature:prayer",
        ":feature:armor",
        ":feature:progress",
        ":feature:settings",
        ":feature:monkmode",
        ":feature:liferules",
        ":platform:blocker",
        ":platform:notifications",
    )
} else {
    logger.warn("Panoplia: Android SDK no encontrado; solo se incluyen los módulos Kotlin puros.")
}
