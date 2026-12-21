# Decisiones de desarrollo

Decisiones no cubiertas por `PANOPLIA_SPEC.md`. Regla: la opción más simple que respete la modularidad (sección 0).

## Fase 0

**D-001. Versiones de herramientas.** Gradle 8.14.3, AGP 8.13.2, Kotlin 2.2.21, KSP 2.2.21-2.0.5, Hilt 2.57.2, Room 2.7.2, Compose BOM 2025.10.01, compileSdk/targetSdk 36, minSdk 26. Es la última combinación estable de la línea AGP 8 / Gradle 8. AGP 9 (Gradle 9, Kotlin integrado en AGP) queda como migración aparte, cuando el MVP esté estable. Todo vive en `gradle/libs.versions.toml`.

**D-002. Interfaces de repositorio en `:core:model`.** El patrón de la sección 2.4 pide que las features usen interfaces de repositorio y que la implementación viva en `:core:database`. Como una feature no puede depender de otra y la lista de la sección 2.1 no tiene `:core:data`, las interfaces van en `com.panoplia.core.model.repository`. Las extensiones de la sección 2.3 (`CircuitStep`, `BlockerController`, `VerseSource`) van en `com.panoplia.core.model.extension` y los eventos en `com.panoplia.core.model.event`.

**D-003. `java.time` en el dominio.** `:domain:*` y `:core:model` usan `java.time.LocalDate`: es JVM, no Android, así que cumple la regla 2.2.2. Si algún día se porta a iOS (sección 11), se sustituye por `kotlinx-datetime`.

**D-004. Módulos Android opcionales sin SDK.** `settings.gradle.kts` incluye los módulos Android solo si encuentra el Android SDK (`local.properties` con `sdk.dir`, `ANDROID_HOME` o `ANDROID_SDK_ROOT`). Así el dominio y la prueba de arquitectura se compilan y prueban en una máquina con solo un JDK. Con el SDK presente se incluye todo.

**D-005. Módulos Hilt de datos en `:app`.** La base de datos, los DAOs y los `@Binds` de repositorios se declaran en `app/.../di`. `:core:database` solo usa `@Inject` (javax.inject), sin Hilt. Cumple la regla 2.2.4: solo `:app` conoce las implementaciones concretas.

**D-006. Almacenamiento en Room.** Los enums se guardan por nombre (texto) y, al leer, un valor desconocido cae a un valor por defecto. Las fechas de calendario se guardan como `epochDay` (Long); los instantes, como milisegundos. Esquemas exportados en `core/database/schemas` (subirlos al repositorio). Nunca `fallbackToDestructiveMigration`: cada cambio de esquema sube la versión y agrega una `Migration` en `PanopliaMigrations`.

**D-007. Prueba de arquitectura.** Módulo JVM `:tests:architecture` (añadido a la estructura de la sección 2.1). Lee los `build.gradle.kts` y las fuentes y falla si: una feature depende de otra feature o de algo que no sea `:core:*`/`:domain:*`; un módulo `:domain:*` usa plugins o imports de Android, Room, Compose, Hilt; `:core:model`/`:core:common` dependen de Android; `:core:*` depende de features/plataforma/app; alguien que no sea `:app` usa `:platform:*`; o un módulo no está declarado en `settings.gradle.kts`. Se ejecuta con `./gradlew test`.

**D-008. SM-2 simplificado, detalles.** Fórmulas en `Sm2Scheduler`: Otra vez → 1 día, facilidad −0,20, repeticiones a 0, +1 fallo. Difícil → intervalo × 1,2, facilidad −0,15. Bien → intervalo × facilidad. Fácil → facilidad +0,15 y intervalo × facilidad × 1,3. Siempre crece al menos un día (salvo Otra vez). Facilidad entre 1,3 y 3,5; intervalo máximo 365 días. Dominado con intervalo ≥ 60 días; un "Otra vez" sobre una tarjeta dominada la devuelve a Repaso. Todo está en `Sm2Config`.

**D-009. Racha congelada.** Una congelación por semana (lunes a domingo) cubre un día fallado aislado, rodeado de días con lectura. Dos días fallados seguidos rompen la racha. Si ayer se falló y hoy aún no hay lectura, ayer cuenta como congelado de forma provisional: leer hoy salva la racha (principio 3: sin castigos). Configurable en `StreakConfig`.

**D-010. Pantalla Hoy en la Fase 0.** Muestra lectura y repaso con datos reales (Room) y la oración deshabilitada ("Fase 2"). El contador es "x/2 misiones" hasta que exista la oración. El XP del día se añade en la Fase 2. La pantalla aún no navega a Leer ni Memorizar (Fase 1).

**D-011. Iconos.** Material3 1.4 ya no incluye `material-icons-core`; los indicadores de estado se dibujan con `Canvas` en `:core:ui` para no sumar la librería de iconos.

**D-012. Copia de seguridad.** `android:allowBackup="false"`: los datos no salen del dispositivo por la copia automática de Google. El respaldo será el JSON versionado de Ajustes (Fase 1).

**D-013. Firma.** El build `release` se firma con la clave de depuración mientras la instalación sea personal por APK.
