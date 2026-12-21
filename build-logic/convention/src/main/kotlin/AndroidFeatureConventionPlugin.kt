import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * Módulo de feature. Solo puede depender de :core:* y :domain:* (regla permanente, sección 2.2).
 * La prueba en :tests:architecture falla si un módulo :feature:* depende de otro.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("panoplia.android.library")
        pluginManager.apply("panoplia.android.compose")
        pluginManager.apply("panoplia.hilt")
        dependencies {
            add("implementation", project(":core:model"))
            add("implementation", project(":core:common"))
            add("implementation", project(":core:ui"))
            add("implementation", libs.lib("androidx-lifecycle-runtime-compose"))
            add("implementation", libs.lib("androidx-lifecycle-viewmodel-compose"))
            add("implementation", libs.lib("androidx-hilt-lifecycle-viewmodel-compose"))
            add("implementation", libs.lib("androidx-navigation-compose"))
            add("implementation", libs.lib("kotlinx-coroutines-core"))
            add("testImplementation", project(":core:testing"))
        }
    }
}
