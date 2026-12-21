# HANDOFF: memoria del proyecto Panoplia

> Registro de trabajo para retomar el proyecto en cualquier sesión. **Léelo antes de empezar** y **actualízalo al terminar** cada bloque de trabajo: estado actual, qué se hizo, qué falta y qué tener en cuenta. Las entradas del registro van de la más reciente a la más antigua.
>
> Documentos relacionados: [PANOPLIA_SPEC.md](PANOPLIA_SPEC.md) (qué construir), [ARCHITECTURE.md](ARCHITECTURE.md) (cómo está construido), [docs/decisions.md](docs/decisions.md) (decisiones D-xxx), [README.md](README.md) (comandos).

## Estado actual

| | |
| --- | --- |
| **Fase** | Fase 1 (MVP) casi completa: falta el recordatorio diario. Pendiente el criterio de salida (2 semanas de uso diario). |
| **Build** | `./gradlew assembleDebug test` verde, sin warnings del compilador. |
| **Pruebas** | 116 pasando (dominio 68, datos 12, features 26, arquitectura 10). |
| **Base de datos** | Room v2 (migración automática desde v1, probada). |
| **APK** | `app/build/outputs/apk/debug/app-debug.apk` (versión 0.2.0). Recorrido completo verificado en el emulador `panoplia` (Android 16, API 36). No probado en un teléfono real. |
| **Git** | Rama `master`. Último commit del usuario: `b64edc5 initial structure` (Fase 0). El trabajo de la Fase 1 está **sin commit**. |
| **Pantallas funcionales** | Primera vez, Hoy, Leer, Memorizar (biblioteca, editor, aprendizaje, repaso), Ajustes (plan, meta, versión, respaldo). |

## Entorno de desarrollo

- **SO:** Windows 11. **JDK:** 24 (el bytecode se compila a JVM 17).
- **Android SDK:** `C:\Users\David\Android\Sdk` con `platform-tools`, `platforms;android-36`, `build-tools;36.0.0` y `cmdline-tools/latest`. Licencias aceptadas. Emulador instalado con la imagen AOSP `android-36/default/x86_64` (sin Google Play) y el AVD `panoplia` (D-032).
- **`local.properties`:** `sdk.dir` apunta a esa ruta. Está en `.gitignore`.
- **Gradle:** wrapper 8.14.3 (`gradlew` / `gradlew.bat`).
- **Emulador:** arrancar con `C:\Users\David\Android\Sdk\emulator\emulator.exe -avd panoplia` (tarda unos 40 s). Instalar con `adb install -r app\build\outputs\apk\debug\app-debug.apk`. Navegar con `tools/emulator-shot.sh <nombre>` (captura y lista de textos con coordenadas) + `adb shell input tap X Y` / `input text 'palabra%sotra'` (sin tildes). Para probar repasos: `adb root`, `adb shell settings put global auto_time 0`, `adb shell date MMDDhhmmYYYY.ss` y reabrir la app; al terminar, devolver la hora y `auto_time 1`. `adb shell pm clear com.panoplia.app` reinicia la app como recién instalada.
- **Git Bash y adb:** usar `MSYS_NO_PATHCONV=1`; si no, rutas como `/sdcard/...` se convierten en rutas de Windows.
- **Instalar `sdkmanager` desde Git Bash no funciona** con paquetes que llevan `;` (cmd los separa). Usar `--package_file=<archivo>` o PowerShell con un archivo de paquetes.
- **Bloqueo de archivos en Windows (frecuente):** si un build falla con `The process cannot access the file because it is being used by another process`, ejecutar `./gradlew --stop` y repetir. No es un error del código. Ocurrió varias veces al compilar muchos módulos.

## Próximos pasos

Para cerrar la Fase 1:

1. [ ] **Commit de la Fase 1** (incluye `core/database/schemas/.../2.json`).
2. [x] ~~Probar en emulador~~ (hecho: primera vez, editor, 5 pasos de aprendizaje, Hoy, lectura con temporizador, repaso al día siguiente, exportar e importar respaldo).
   [ ] Probar en el teléfono real (`adb install -r app\build\outputs\apk\debug\app-debug.apk`), sobre todo el selector de archivos del respaldo y el teclado.
3. [ ] **Recordatorio diario** (D-027): hora en Ajustes (nueva columna en `settings`, migración v2→v3), alarma diaria inexacta, notificación, permiso `POST_NOTIFICATIONS` (Android 13+), receptor de arranque. Probablemente en `:platform:notifications` detrás de una interfaz en `:core:model`.
4. [ ] **Criterio de salida:** usar la app a diario 2 semanas y anotar aquí los ajustes que pida el uso real.

Después (según el roadmap del spec):

5. [ ] **Fase 1.5, Modo Monje base:** bloqueo matutino y de apps por horario con las válvulas de seguridad (sección 8.3). Registrar `CircuitStep` de lectura, repaso y oración.
6. [ ] **Fase 2, armadura:** XP a partir de `progress_events`, reglas `xp_rules`, niveles, siete piezas, rango, misiones, oración (`:feature:prayer`), reglas de vida.

## Pendientes y deuda conocida

- **Verificación visual solo en emulador** con tema claro; el tema oscuro y el estilo Solo Leveling no se han visto en pantalla real. No se probó con textos muy largos ni con el teclado abierto sobre campos bajos.
- La pantalla de arranque del sistema muestra el icono genérico de Android unos segundos (no hay icono ni splash propios).
- **Sin pruebas de UI** (Compose) ni instrumentadas.
- **Recordatorio diario** sin implementar (D-027).
- Las pantallas calculan "hoy" al crearse el ViewModel: si la app queda abierta pasada la medianoche, no cambian de día hasta volver a entrar.
- `combine` en los casos de uso puede emitir un estado intermedio (un fotograma) cuando dos flujos del mismo origen cambian a la vez.
- `VerseSource` no se usa todavía: el editor guarda directamente lo que el usuario pega.
- La revisión semanal del domingo, el calendario de constancia y las estadísticas son de la Fase 3 (`:feature:progress` vacío).
- `:app` aún no depende de `:platform:blocker` ni de las features vacías.
- Migración a AGP 9 / Gradle 9 pendiente (D-001).
- Sin icono propio de la app ni tema de ventana (se usa `Theme.Material.NoActionBar`).

## Registro de trabajo

### 2026-12-20: emulador y verificación de la Fase 1

- Instalados el emulador (37.3) y la imagen AOSP `system-images;android-36;default;x86_64`; creado el AVD `panoplia` a mano (D-032). WHPX disponible.
- Recorrido completo en el emulador: primera vez → editor → 5 pasos de aprendizaje → Hoy → Leer (temporizador, nota) → al día siguiente (fecha adelantada con `adb root`) racha protegida y repaso con pista y comparación → Ajustes → exportar respaldo (JSON revisado) → cambiar meta → importar (vuelve a la meta original). Sin cierres inesperados.
- **Hallazgos corregidos:**
  1. Recursos con el mismo nombre en dos features se pisaban ("Volver" en lugar de "Atrás"). Prefijos por módulo y nueva regla en la prueba de arquitectura (D-028), verificada con un duplicado temporal.
  2. Fechas en inglés con el teléfono en inglés. Nuevo `formatDate()` en `:core:ui` con el idioma de la app (D-029).
  3. Lila por defecto en barra inferior, tarjetas y diálogos. Colores de contenedor y terciario en los tres esquemas (D-031).
  4. "Bien" y "Fácil" daban el mismo intervalo con intervalos cortos. SM-2 garantiza Difícil < Bien < Fácil; 2 pruebas nuevas escritas antes del arreglo (D-030).
- Verificado tras los arreglos: fecha "Lunes, 21 de diciembre de 2026", colores cálidos, botón "Atrás", meta semanal reiniciada en la semana nueva.
- `tools/emulator-shot.sh` añadido al repositorio. 116 pruebas en verde, sin warnings.

### 2026-12-20: Fase 1 (MVP)

Se construyó casi toda la Fase 1 en un bloque, con pruebas en cada capa. Decisiones D-014 a D-027 en `docs/decisions.md`.

- **Dominio**
  - Nuevo `:domain:reading`: `BibleBooks` (66 libros, 1189 capítulos) y `ReadingPlanner` (libre, por libro, Biblia en un año; avance por días leídos). 7 pruebas.
  - `:domain:srs/recall`: tokenización, cloze 25/50 %, primeras letras, comparación palabra por palabra con tolerancia a errores de tipeo, pasos de aprendizaje y modo de repaso inverso. 19 pruebas.
  - `ObserveWeeklyGoalStatus` en `:domain:srs`, compartido por Hoy y Memorizar. 4 pruebas.
- **Modelo:** `AppSettings`, `ReadingPlanConfig`, `VerseWithCard`, `Card.learnedAt`; repositorios `SettingsRepository`, `WeeklyGoalRepository`, `BackupRepository`; `VerseRepository` ampliado; `weekStart()`/`weekEnd()` en `:core:common`.
- **Datos:** Room v2 con `AutoMigration` (tablas `settings`, `weekly_goals`, `progress_events`; columna `cards.learned_at`). Repositorios nuevos, `RoomProgressEventSink` y respaldo JSON versionado con validación. 12 pruebas, incluida la de migración. Se corrigió el orden de tareas para que el esquema exportado esté en los assets de prueba en un build limpio.
- **`:core:testing`:** dobles compartidos para las pruebas de features.
- **Leer:** sugerencia del plan, temporizador que rellena los minutos, nota de una línea, versión mínima, evento `ReadingCompleted`. 7 pruebas.
- **Memorizar:** biblioteca ordenada por urgencia con meta semanal y aviso de exceso de repasos; editor con categorías y borrado; sesión de aprendizaje de 5 pasos; repaso con respuesta opcional, pista, comparación e intervalos en los botones; eventos `VerseLearned`, `ReviewGraded`, `VerseMastered`. 9 pruebas.
- **Ajustes:** plan de lectura, meta semanal, versión bíblica por defecto, exportar e importar respaldo con confirmación. **Primera vez:** bienvenida, plan, meta y paso directo al primer versículo y su aprendizaje. 7 pruebas.
- **Hoy:** meta semanal, misión opcional de versículo nuevo (solo si se permite), botón que lleva al siguiente paso pendiente. 3 pruebas.
- **App:** barra inferior (Hoy, Leer, Memorizar, Ajustes), destino inicial según la primera vez, snackbar para mensajes, `material-icons-core`. Versión 0.2.0.
- **No hecho:** recordatorio diario; prueba en dispositivo.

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
