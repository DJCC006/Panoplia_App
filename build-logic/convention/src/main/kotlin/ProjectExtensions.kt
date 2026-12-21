import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.version(alias: String): String =
    findVersion(alias).get().requiredVersion

internal fun VersionCatalog.lib(alias: String) = findLibrary(alias).get()

/** Bytecode 17 para todo el proyecto (compatible con cualquier JDK >= 17 instalado). */
internal val PanopliaJvmTarget = JvmTarget.JVM_17
internal val PanopliaJavaVersion = JavaVersion.VERSION_17

internal fun Project.configureKotlinAndroid(extension: CommonExtension<*, *, *, *, *, *>) {
    extension.apply {
        compileSdk = libs.version("compileSdk").toInt()
        defaultConfig {
            minSdk = libs.version("minSdk").toInt()
        }
        compileOptions {
            sourceCompatibility = PanopliaJavaVersion
            targetCompatibility = PanopliaJavaVersion
        }
    }
    extensions.getByType<KotlinAndroidProjectExtension>().compilerOptions {
        jvmTarget.set(PanopliaJvmTarget)
    }
}

internal fun Project.configureKotlinJvm() {
    extensions.getByType<org.gradle.api.plugins.JavaPluginExtension>().apply {
        sourceCompatibility = PanopliaJavaVersion
        targetCompatibility = PanopliaJavaVersion
    }
    extensions.getByType<KotlinJvmProjectExtension>().compilerOptions {
        jvmTarget.set(PanopliaJvmTarget)
    }
}
