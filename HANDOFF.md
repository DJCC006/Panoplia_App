# HANDOFF: memoria del proyecto Panoplia

> Registro de trabajo para retomar el proyecto en cualquier sesión. **Léelo antes de empezar** y **actualízalo al terminar** cada bloque de trabajo: estado actual, qué se hizo, qué falta y qué tener en cuenta. Las entradas del registro van de la más reciente a la más antigua.
>
> Documentos relacionados: [PANOPLIA_SPEC.md](PANOPLIA_SPEC.md) (qué construir), [ARCHITECTURE.md](ARCHITECTURE.md) (cómo está construido), [docs/decisions.md](docs/decisions.md) (decisiones D-xxx), [README.md](README.md) (comandos).

## Estado actual

| | |
| --- | --- |
| **Fase** | Fase 0 completada. Siguiente: Fase 1 (MVP). |
| **Build** | `./gradlew assembleDebug test` verde, sin warnings del compilador. |
| **Pruebas** | 50 pasando (dominio 36, arquitectura 9, DAOs 3, ViewModel 2). |
| **APK** | `app/build/outputs/apk/debug/app-debug.apk` se genera. No probado aún en dispositivo ni emulador. |
| **Git** | Rama `master`. Todo el trabajo de la Fase 0 está **sin commit** (solo existe el commit inicial con el spec). |
| **Pantallas funcionales** | Hoy (lectura, repasos y racha con datos reales; oración deshabilitada). |

## Entorno de desarrollo

- **SO:** Windows 11. **JDK:** 24 (el bytecode se compila a JVM 17).
- **Android SDK:** `C:\Users\David\Android\Sdk` con `platform-tools`, `platforms;android-36`, `build-tools;36.0.0` y `cmdline-tools/latest`. Licencias aceptadas.
- **`local.properties`:** `sdk.dir` apunta a esa ruta. Está en `.gitignore`.
- **Gradle:** wrapper 8.14.3 (`gradlew` / `gradlew.bat`).
- **Instalar `sdkmanager` desde Git Bash no funciona** con paquetes que llevan `;` (cmd los separa). Usar `--package_file=<archivo>` o PowerShell con un archivo de paquetes.
- **Bloqueo de archivos en Windows:** si un build falla con `The process cannot access the file because it is being used by another process`, ejecutar `./gradlew --stop` y repetir. No es un error del código.

## Próximos pasos (Fase 1, MVP)

Orden sugerido. Criterio de salida del spec: usar la app a diario durante 2 semanas.

1. [ ] **Commit de la Fase 0** (incluye `core/database/schemas/.../1.json`).
2. [ ] **Probar el APK en un dispositivo** (`adb install -r app\build\outputs\apk\debug\app-debug.apk`).
3. [ ] **`:feature:reading`:** registrar lectura (pasaje, minutos, nota de una línea), temporizador, "versión mínima" de 5 minutos. Emitir `ReadingCompleted`.
4. [ ] **Plan de lectura:** libre, por libro o Biblia en un año (solo sugiere el pasaje del día). Requiere decidir dónde vive la lógica del plan (probablemente un módulo `:domain:*` o en la propia feature).
5. [ ] **`:feature:memorization`:** biblioteca (añadir versículo con `VerseSource` manual, categoría), sesión de aprendizaje de 5 pasos (leer ×3, cloze 25 %, cloze 50 %, primeras letras, escribir de memoria con comparación), cola de repaso con calificación usando `Scheduler`, registro en `ReviewLog`. La lógica de cloze y comparación de texto debe ser Kotlin puro y probada.
6. [ ] **Meta semanal:** entidad `WeeklyGoal` (migración v1→v2), uso de `NewVersePolicy` en Hoy y en Memorizar.
7. [ ] **`ProgressEventSink`:** implementación mínima (aunque el XP llegue en la Fase 2) para que las features ya emitan eventos.
8. [ ] **`:feature:settings`:** versión bíblica, recordatorio, respaldo JSON versionado (exportar/importar).
9. [ ] **Navegación:** conectar los callbacks de `TodayRoute` (`onOpenReading`, `onOpenReview`, `onStartSession`) en `PanopliaNavHost`; barra inferior.
10. [ ] **Flujo de primera vez** (plan, meta, primer versículo). Las reglas de vida son de la Fase 2.

## Pendientes y deuda conocida

- `:app` aún no depende de `:platform:blocker` ni de las features vacías.
- `TodayScreen` calcula "hoy" al suscribirse: si la app queda abierta pasada la medianoche no cambia de día hasta volver a suscribirse.
- `combine` en `ObserveTodayUseCase` puede emitir un estado intermedio (un fotograma) cuando dos flujos del mismo origen cambian a la vez.
- Migración a AGP 9 / Gradle 9 pendiente (D-001).
- Aún no hay icono de la app ni tema de ventana propio (se usa `Theme.Material.NoActionBar`).
- No hay pruebas de migración (no hacen falta hasta la v2 de la base de datos; el esquema de la v1 ya está exportado y enlazado como asset de prueba).

## Registro de trabajo

### 2026-12-20: documentación de arquitectura y memoria

- Creados `ARCHITECTURE.md` (arquitectura modular completa tal como está implementada) y este `HANDOFF.md`.
- Movido `domain/progression/src/main/kotlin/.../README.md` a `domain/progression/README.md` (estaba dentro de las fuentes).
- **Convención acordada con el usuario:** ambos archivos se mantienen siempre al día. Cada bloque de trabajo termina actualizando `HANDOFF.md` (estado, registro, próximos pasos) y, si cambia la estructura, `ARCHITECTURE.md`.

### 2026-12-20: instalación del Android SDK y verificación completa

- Descargadas las command-line tools de Google (`commandlinetools-win-17093898_latest.zip`, SHA-1 verificado) en `C:\Users\David\Android\Sdk`. Instalados `platform-tools`, `platforms;android-36`, `build-tools;36.0.0`. Licencias aceptadas con autorización del usuario.
- Creado `local.properties`.
- Primer build Android: todo compiló sin errores. Pruebas de Robolectric (DAOs) y del ViewModel en verde. Room generó `core/database/schemas/com.panoplia.core.database.PanopliaDatabase/1.json`.
- Corregido el aviso de obsolescencia de `hiltViewModel`: se usa `androidx.hilt:hilt-lifecycle-viewmodel-compose` (`androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel`) en lugar de `hilt-navigation-compose` en el convention plugin de features.
- README actualizado con los requisitos del SDK.

### 2026-12-20: Fase 0 (estructura, dominio, datos, pantalla Hoy)

- Leído y analizado `PANOPLIA_SPEC.md`. Se decidió empezar por la Fase 0 y no adelantar fases (riesgo "querer construir todo a la vez").
- **Build:** wrapper Gradle 8.14.3, catálogo `gradle/libs.versions.toml`, 7 convention plugins en `build-logic/`, accesores tipados de proyecto. Módulos Android incluidos solo si hay SDK (D-004).
- **Módulos:** todos los de la sección 2.1 del spec, más `:tests:architecture`.
- **`:core:model`:** modelos (`Verse`, `Card`, `ReviewLog`, `ReadingLog`…), `ProgressEvent`, interfaces de extensión (`CircuitStep`, `BlockerController`, `VerseSource`) e interfaces de repositorio (D-002).
- **`:core:common`:** `TimeProvider`, `DispatcherProvider`.
- **`:domain:srs`:** `Sm2Scheduler` detrás de `Scheduler`, `Sm2Config`, `NewVersePolicy`. 26 pruebas escritas antes de cualquier UI (D-008).
- **`:domain:progression`:** `StreakCalculator` con racha congelada semanal y congelación provisional de ayer. 10 pruebas (D-009).
- **`:core:database`:** Room v1 con `verses`, `cards`, `review_logs`, `reading_logs`; DAOs; repositorios; mappers. `VerseDao` es clase abstracta para la transacción versículo + tarjeta (D-006).
- **`:core:ui`:** `PanopliaTheme` con estilos `SOBER` y `SOLO_LEVELING`; `MissionCard`, `StatPill`, `CompletionIndicator` dibujado con Canvas (D-011).
- **`:feature:today`:** pantalla Hoy con racha, contador de misiones x/2, lectura, repasos y oración deshabilitada; previews en ambos estilos (D-010).
- **`:app`:** Hilt (`DatabaseModule`, `RepositoryModule`, `DomainModule`, `CommonModule`), navegación con la ruta `today`, `allowBackup=false` (D-012), release firmado con la clave de depuración (D-013).
- **Prueba de arquitectura:** 9 reglas; comprobado que falla al introducir a propósito `:feature:today → :feature:reading` (D-007).
- Documentados `README.md` y `docs/decisions.md` (D-001 a D-013).
