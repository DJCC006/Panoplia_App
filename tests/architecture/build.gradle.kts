plugins {
    alias(libs.plugins.panoplia.jvm.library)
}

tasks.test {
    // La prueba lee los build.gradle.kts y fuentes de todo el repositorio.
    systemProperty("panoplia.rootDir", rootDir.absolutePath)
    inputs.files(
        fileTree(rootDir) {
            include("**/build.gradle.kts", "**/src/main/**/*.kt", "**/src/main/res/**/*.xml", "settings.gradle.kts")
            exclude("**/build/**", "build-logic/**", ".gradle/**")
        },
    ).withPathSensitivity(PathSensitivity.RELATIVE)
}
