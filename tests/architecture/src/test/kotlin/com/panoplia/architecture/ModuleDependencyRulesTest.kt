package com.panoplia.architecture

import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * Reglas permanentes de la sección 2.2, verificadas sobre los build.gradle.kts y las fuentes.
 * Si alguna falla, la solución es mover la abstracción a :core:* (interfaz o evento),
 * no relajar la regla.
 */
class ModuleDependencyRulesTest {

    private val root = File(
        System.getProperty("panoplia.rootDir") ?: error("Falta la propiedad panoplia.rootDir"),
    )

    /** Módulo Gradle descubierto en disco, por ejemplo ":feature:today". */
    private data class Module(val path: String, val dir: File) {
        val buildFile = File(dir, "build.gradle.kts")
        val group: String get() = path.split(":").getOrElse(1) { "" }
    }

    private val modules: List<Module> by lazy {
        root.walkTopDown()
            .onEnter { it.name !in setOf("build", ".gradle", ".git", "build-logic", "src", ".idea") }
            .filter { it.isFile && it.name == "build.gradle.kts" && it.parentFile != root }
            .map { file ->
                val rel = file.parentFile.relativeTo(root).invariantSeparatorsPath
                Module(":" + rel.replace('/', ':'), file.parentFile)
            }
            .toList()
    }

    private fun modulesIn(group: String) = modules.filter { it.group == group }

    /** Dependencias de proyecto declaradas, en forma ":a:b". Soporta project(":a:b") y projects.a.b. */
    private fun projectDependencies(module: Module): Set<String> = parseProjectDependencies(module.buildFile.readText())

    private fun parseProjectDependencies(text: String): Set<String> {
        val stringForm = Regex("""project\(\s*"(:[\w:-]+)"\s*\)""").findAll(text).map { it.groupValues[1] }
        val accessorForm = Regex("""\bprojects((?:\.\w+)+)""").findAll(text).map { m ->
            m.groupValues[1].split('.').filter { it.isNotEmpty() }.joinToString(":", prefix = ":") { camelToKebab(it) }
        }
        return (stringForm + accessorForm).toSet()
    }

    private fun camelToKebab(s: String) = s.replace(Regex("([a-z0-9])([A-Z])"), "$1-$2").lowercase()

    private fun sourceFiles(module: Module): Sequence<File> =
        File(module.dir, "src").walkTopDown().filter { it.isFile && (it.extension == "kt" || it.extension == "java") }

    @Test
    fun `se descubren los modulos del proyecto`() {
        assertTrue("No se encontraron módulos :domain:*", modulesIn("domain").isNotEmpty())
        assertTrue("No se encontraron módulos :core:*", modulesIn("core").isNotEmpty())
    }

    @Test
    fun `el analizador detecta ambas formas de dependencia de proyecto`() {
        val deps = parseProjectDependencies(
            """
            dependencies {
                implementation(project(":feature:reading"))
                implementation(projects.feature.monkmode)
                implementation(projects.core.model)
            }
            """.trimIndent(),
        )
        assertTrue(":feature:reading" in deps)
        assertTrue(":feature:monkmode" in deps)
        assertTrue(":core:model" in deps)
    }

    @Test
    fun `ninguna feature depende de otra feature`() {
        val violations = modulesIn("feature").flatMap { module ->
            projectDependencies(module).filter { it.startsWith(":feature:") }.map { "${module.path} -> $it" }
        }
        assertNoViolations("Una feature no puede depender de otra feature (sección 2.2.1)", violations)
    }

    @Test
    fun `las features solo dependen de core y domain`() {
        val violations = modulesIn("feature").flatMap { module ->
            projectDependencies(module)
                .filterNot { it.startsWith(":core:") || it.startsWith(":domain:") }
                .map { "${module.path} -> $it" }
        }
        assertNoViolations("Las features solo pueden depender de :core:* y :domain:*", violations)
    }

    @Test
    fun `domain es Kotlin puro`() {
        val forbiddenPlugins = listOf("android", "compose", "room", "hilt", "ksp")
        val violations = modulesIn("domain").flatMap { module ->
            val text = module.buildFile.readText()
            val pluginAliases = Regex("""libs\.plugins\.([\w.]+)""").findAll(text).map { it.groupValues[1] }.toList() +
                Regex("""id\(\s*"([\w.]+)"\s*\)""").findAll(text).map { it.groupValues[1] }.toList()
            val pluginViolations = pluginAliases
                .filter { alias -> forbiddenPlugins.any { alias.contains(it, ignoreCase = true) } }
                .map { "${module.path}: plugin '$it'" }
            val depViolations = projectDependencies(module)
                .filterNot { it == ":core:model" || it == ":core:common" || it.startsWith(":domain:") }
                .map { "${module.path} -> $it" }
            val importViolations = sourceFiles(module).flatMap { file ->
                file.readLines().filter { line ->
                    val l = line.trim()
                    l.startsWith("import android.") || l.startsWith("import androidx.") || l.startsWith("import dagger.")
                }.map { "${file.relativeTo(root).invariantSeparatorsPath}: ${it.trim()}" }
            }
            pluginViolations + depViolations + importViolations
        }
        assertNoViolations("Los módulos :domain:* deben ser Kotlin puro (sección 2.2.2)", violations)
    }

    @Test
    fun `core model y common no dependen de Android`() {
        val pure = modules.filter { it.path == ":core:model" || it.path == ":core:common" }
        val violations = pure.flatMap { module ->
            val text = module.buildFile.readText()
            val plugin = if (text.contains("android", ignoreCase = true)) listOf("${module.path}: usa un plugin Android") else emptyList()
            val imports = sourceFiles(module).flatMap { f ->
                f.readLines().filter { it.trim().startsWith("import android") }.map { "${f.name}: ${it.trim()}" }
            }
            plugin + imports
        }
        assertNoViolations(":core:model y :core:common deben poder compilarse sin Android", violations)
    }

    @Test
    fun `core no depende de feature, platform ni app`() {
        val violations = modulesIn("core").flatMap { module ->
            projectDependencies(module)
                .filter { it.startsWith(":feature:") || it.startsWith(":platform:") || it == ":app" }
                .map { "${module.path} -> $it" }
        }
        assertNoViolations("Los módulos :core:* no conocen features ni plataforma", violations)
    }

    @Test
    fun `solo app usa los modulos platform`() {
        val violations = modules.filter { it.path != ":app" && it.group != "platform" }.flatMap { module ->
            projectDependencies(module).filter { it.startsWith(":platform:") }.map { "${module.path} -> $it" }
        }
        assertNoViolations("Solo :app conoce las implementaciones de :platform:* (sección 2.2.3)", violations)
    }

    @Test
    fun `cada modulo en disco esta declarado en settings`() {
        val settings = File(root, "settings.gradle.kts").readText()
        val missing = modules.filterNot { settings.contains("\"${it.path}\"") }.map { it.path }
        assertNoViolations("Módulos sin declarar en settings.gradle.kts", missing)
    }

    @Test
    fun `ningun recurso se define con el mismo nombre en dos modulos`() {
        // Al fusionar recursos en :app, un nombre repetido hace que un módulo pise el texto
        // del otro sin aviso. Cada módulo usa su propio prefijo (por ejemplo, settings_action_back).
        val resourceRegex = Regex("""<(string|plurals|string-array|color|dimen|style)\s+name="([^"]+)"""")
        val owners = mutableMapOf<String, MutableSet<String>>()
        modules.forEach { module ->
            File(module.dir, "src/main/res").walkTopDown()
                .filter { it.isFile && it.extension == "xml" && it.parentFile.name.startsWith("values") }
                .forEach { file ->
                    resourceRegex.findAll(file.readText()).forEach { m ->
                        owners.getOrPut("${m.groupValues[1]}/${m.groupValues[2]}") { mutableSetOf() } += module.path
                    }
                }
        }
        val violations = owners.filter { it.value.size > 1 }.map { (name, mods) -> "$name en ${mods.sorted().joinToString()}" }
        assertNoViolations("Recursos con el mismo nombre en varios módulos", violations)
    }

    private fun assertNoViolations(rule: String, violations: List<String>) {
        if (violations.isNotEmpty()) {
            fail("$rule:\n" + violations.joinToString("\n") { "  - $it" })
        }
    }
}
