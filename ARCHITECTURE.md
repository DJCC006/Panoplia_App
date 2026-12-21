# Arquitectura de Panoplia

> Documento vivo. Describe la arquitectura **tal como está implementada**. Se actualiza en cada cambio que añada, quite o reorganice módulos, interfaces, entidades o reglas. La especificación de producto está en [PANOPLIA_SPEC.md](PANOPLIA_SPEC.md), el registro de trabajo en [HANDOFF.md](HANDOFF.md) y las decisiones puntuales en [docs/decisions.md](docs/decisions.md).

Última actualización: 2026-12-20 (Fase 0 completada).

## 1. Principios

1. **Modularidad estricta.** Cada funcionalidad es un módulo Gradle con una frontera clara. Una feature se puede añadir, cambiar o quitar sin tocar las demás.
2. **Dominio puro.** Las reglas (repaso espaciado, racha, XP, niveles) son Kotlin sin Android, probadas con pruebas unitarias.
3. **Comunicación por contratos.** Los módulos se hablan mediante interfaces y eventos definidos en `:core:model`, nunca con referencias directas entre features.
4. **Un solo ensamblador.** `:app` es el único módulo que conoce las implementaciones concretas y las conecta con Hilt.
5. **Local y privado.** Sin red, cuentas ni analítica. Room (SQLite) es el único almacenamiento.
6. **Configuración, no constantes.** Los valores de balance (intervalos, metas, congelaciones, XP) viven en objetos `*Config` que se inyectan desde `:app`.

## 2. Mapa de módulos

```
panoplia_app/
├── app/                    :app
├── core/
│   ├── model/              :core:model         Kotlin puro
│   ├── common/             :core:common        Kotlin puro
│   ├── database/           :core:database      Android (Room)
│   └── ui/                 :core:ui            Android (Compose)
├── domain/
│   ├── srs/                :domain:srs         Kotlin puro
│   └── progression/        :domain:progression Kotlin puro
├── feature/
│   ├── today/              :feature:today      Implementado (Fase 0)
│   ├── reading/            :feature:reading    Vacío (Fase 1)
│   ├── memorization/       :feature:memorization Vacío (Fase 1)
│   ├── settings/           :feature:settings   Vacío (Fase 1)
│   ├── progress/           :feature:progress   Vacío (Fase 1/3)
│   ├── prayer/             :feature:prayer     Vacío (Fase 2)
│   ├── armor/              :feature:armor      Vacío (Fase 2)
│   └── monkmode/           :feature:monkmode   Vacío (Fase 1.5)
├── platform/
│   └── blocker/            :platform:blocker   Vacío (Fase 1.5)
├── tests/
│   └── architecture/       :tests:architecture Kotlin puro (solo pruebas)
├── build-logic/            Convention plugins (build incluido)
├── gradle/libs.versions.toml  Catálogo de versiones
└── docs/decisions.md
```

### 2.1 Responsabilidad de cada módulo

| Módulo | Tipo | Responsabilidad | Contenido actual |
| --- | --- | --- | --- |
| `:app` | Android app | Punto de entrada, navegación, ensamblado de DI. Sin lógica de negocio. | `PanopliaApplication`, `MainActivity`, `PanopliaNavHost` (ruta `today`), módulos Hilt `DatabaseModule`, `RepositoryModule`, `DomainModule`, `CommonModule` |
| `:core:model` | JVM | Modelos de dominio, eventos, interfaces de repositorio y de extensión | `Verse`, `VerseCategory`, `ArmorPieceId`, `Card`, `CardStage`, `Grade`, `RecallMode`, `ReviewLog`, `ReadingLog`; `event/ProgressEvent`, `ProgressEventSink`; `extension/CircuitStep`, `BlockerController`, `LockState`, `VerseSource`; `repository/VerseRepository`, `ReviewLogRepository`, `ReadingRepository` |
| `:core:common` | JVM | Utilidades transversales inyectables | `TimeProvider` / `SystemTimeProvider`, `DispatcherProvider` / `DefaultDispatcherProvider` |
| `:core:database` | Android lib | Room: entidades, DAOs, migraciones e implementaciones de repositorio | `PanopliaDatabase` (v1), `PanopliaMigrations`, 4 entidades, 3 DAOs, `Mappers.kt`, `RoomVerseRepository`, `RoomReviewLogRepository`, `RoomReadingRepository` |
| `:core:ui` | Android lib + Compose | Tema intercambiable y componentes reutilizables | `PanopliaTheme`, `PanopliaVisualStyle` (`SOBER`, `SOLO_LEVELING`); `MissionCard`, `StatPill`, `CompletionIndicator` |
| `:domain:srs` | JVM | Repaso espaciado y control de carga | `Scheduler`, `Sm2Scheduler`, `Sm2Config`, `isDue()`, `becameMastered()`, `NewVersePolicy`, `NewVersePolicyConfig`, `NewVerseDecision` |
| `:domain:progression` | JVM | Racha; en la Fase 2, XP, niveles, rangos y reglas de XP | `StreakCalculator`, `StreakConfig`, `Streak` |
| `:feature:today` | Android feature | Pantalla Hoy y misiones del día | `TodayRoute`, `TodayScreen`, `TodayViewModel`, `TodayUiState`, `ObserveTodayUseCase`, `TodaySummary`, strings |
| `:feature:*` (resto) | Android feature | Ver tabla de fases en el spec | Solo `build.gradle.kts` |
| `:platform:blocker` | Android lib | Servicio de accesibilidad, overlay, alarmas. Implementa `BlockerController`. | Solo `build.gradle.kts` |
| `:tests:architecture` | JVM | Verificación automática de las reglas de dependencia | `ModuleDependencyRulesTest` |

### 2.2 Grafo de dependencias actual

```mermaid
graph TD
    app[":app"]
    today[":feature:today"]
    otherFeatures[":feature:* (vacíos)"]
    db[":core:database"]
    ui[":core:ui"]
    model[":core:model"]
    common[":core:common"]
    srs[":domain:srs"]
    prog[":domain:progression"]
    blocker[":platform:blocker"]

    app --> today
    app --> db
    app --> ui
    app --> srs
    app --> prog
    app --> model
    app --> common

    today --> model
    today --> common
    today --> ui
    today --> prog
    otherFeatures --> model
    otherFeatures --> common
    otherFeatures --> ui

    db --> model
    srs --> model
    prog --> model
    blocker --> model
```

`:app` todavía no depende de `:platform:blocker` ni de las features vacías; se añadirán al conectarlas.

## 3. Reglas de dependencia (permanentes)

| # | Regla | Cómo se hace cumplir |
| --- | --- | --- |
| 1 | `:feature:*` solo depende de `:core:*` y `:domain:*`. Nunca de otro `:feature:*`. | `ModuleDependencyRulesTest` |
| 2 | `:domain:*` es Kotlin puro: sin plugins ni imports de Android, Room, Compose, Hilt o KSP. Solo puede depender de `:core:model`, `:core:common` y otros `:domain:*`. | `ModuleDependencyRulesTest` |
| 3 | `:core:model` y `:core:common` no usan Android. | `ModuleDependencyRulesTest` |
| 4 | `:core:*` no depende de `:feature:*`, `:platform:*` ni `:app`. | `ModuleDependencyRulesTest` |
| 5 | Solo `:app` depende de `:platform:*`. Las features usan `BlockerController`. | `ModuleDependencyRulesTest` |
| 6 | Todo módulo en disco está declarado en `settings.gradle.kts`. | `ModuleDependencyRulesTest` |
| 7 | Solo `:app` conoce implementaciones concretas y declara módulos Hilt de enlace. | Revisión de código |

La prueba lee los `build.gradle.kts` y reconoce `project(":a:b")` y los accesores `projects.a.b`. Las dependencias que añaden los convention plugins (por ejemplo, feature → core) no aparecen en esos archivos y están permitidas por diseño. Si una regla falla, la solución es mover la abstracción a `:core:model` (interfaz o evento), no relajar la regla.

## 4. Mecanismos de extensión

| Mecanismo | Contrato | Productor | Consumidor | Estado |
| --- | --- | --- | --- | --- |
| Eventos de progreso | `ProgressEvent` (`ReadingCompleted`, `ReviewGraded`, `VerseLearned`, `VerseMastered`, `PrayerLogged`), `ProgressEventSink` | Cada feature | `:domain:progression` → `XpEvent` | Contrato definido; sin implementación del sink (Fase 1/2) |
| Reglas de XP declarativas | `xp_rules` (configuración) | — | `:domain:progression` | Pendiente (Fase 2) |
| Circuito del día | `CircuitStep { id; isCompleted(): Flow<Boolean> }` | Cada feature registra su paso (multibinding Hilt en `:app`) | Modo Monje | Contrato definido; sin pasos registrados |
| Bloqueo | `BlockerController { state: Flow<LockState>; reevaluate() }` | `:platform:blocker` | `:feature:monkmode` | Contrato definido |
| Piezas de la armadura | `ArmorPieceId` (value class; las piezas son datos) | Datos | Progresión | Ids definidos; `ArmorPiece` pendiente (Fase 2) |
| Fuente de texto bíblico | `VerseSource { id; lookup(reference) }` | Fuente manual (Fase 1) | Memorización | Contrato definido |
| Tema visual | `PanopliaVisualStyle` en `PanopliaTheme` | `:core:ui` | Toda la UI | Implementado (sobrio y Solo Leveling) |
| Algoritmo de repaso | `Scheduler` | `Sm2Scheduler` (FSRS en Fase 4) | Memorización | Implementado |

## 5. Patrón dentro de cada feature

Flujo unidireccional:

```
UI (Compose)  →  ViewModel  →  UseCase  →  Repository (interfaz en :core:model)
   ↑ StateFlow<UiState>                       ↓ implementación en :core:database, enlazada en :app
```

- **Route + Screen.** `XxxRoute` obtiene el ViewModel con `hiltViewModel()` y recoge el estado con `collectAsStateWithLifecycle()`. `XxxScreen` es sin estado (recibe `UiState` y lambdas) y tiene `@Preview`.
- **Estado.** Un único objeto inmutable (`sealed interface XxxUiState` con `Loading` / `Ready`) expuesto como `StateFlow` mediante `stateIn(viewModelScope, WhileSubscribed(5_000), Loading)`.
- **UseCase.** Clase con `@Inject constructor` y `operator fun invoke()`. Combina repositorios y servicios de dominio.
- **Navegación.** La feature expone solo su `Route` con callbacks (`onOpenReading`, etc.). `:app` decide a dónde lleva cada callback, así ninguna feature conoce a otra.
- **Textos.** Siempre en `res/values/strings.xml` del módulo (español), con `plurals` cuando haya cantidades.
- **Pruebas.** ViewModel con repositorios falsos (`MutableStateFlow`), `UnconfinedTestDispatcher` como `Main` y Turbine.

Ejemplo de referencia: `:feature:today` (`ObserveTodayUseCase` combina `ReadingRepository`, `VerseRepository`, `StreakCalculator` y `TimeProvider`).

## 6. Capa de datos

### 6.1 Base de datos (`PanopliaDatabase`, versión 1)

| Tabla | Entidad | Columnas | Relaciones e índices |
| --- | --- | --- | --- |
| `verses` | `VerseEntity` | `id`, `reference`, `text`, `version`, `category`, `armor_piece_id`, `created_at` | — |
| `cards` | `CardEntity` | `id`, `verse_id`, `stage`, `due_date`, `interval_days`, `ease_factor`, `repetitions`, `lapses` | FK `verse_id` → `verses.id` (CASCADE); índice único `verse_id`; índice `due_date` |
| `review_logs` | `ReviewLogEntity` | `id`, `card_id`, `reviewed_at`, `grade`, `recall_mode`, `duration_millis` | FK `card_id` → `cards.id` (CASCADE); índice `card_id` |
| `reading_logs` | `ReadingLogEntity` | `id`, `date`, `passage`, `minutes`, `note` | índice `date` |

Pendientes según el spec: `PrayerLog`, `HabitRule`, `HabitCheck`, `WeeklyGoal`, `XpEvent`, `BlockRule`, `BlockAttempt`, `Settings`.

### 6.2 Convenciones

- Enums guardados por nombre; si el valor no se reconoce al leer, se usa uno por defecto (`enumValueOrDefault`).
- Fechas de calendario como `epochDay` (`LocalDate.toEpochDay()`); instantes como milisegundos.
- Un versículo tiene exactamente una tarjeta: `VerseDao.insertVerseWithCard` las crea en una transacción.
- Las entidades no salen de `:core:database`: los repositorios devuelven modelos de `:core:model` (ver `Mappers.kt`).
- Esquemas exportados en `core/database/schemas/` (se suben al repositorio).
- Migraciones: cada cambio de esquema sube `PanopliaDatabase.VERSION` y añade una `Migration` en `PanopliaMigrations.ALL`. Prohibido `fallbackToDestructiveMigration`.

## 7. Dominio

### 7.1 Repaso espaciado (`:domain:srs`)

Etapas: `NEW → LEARNING → REVIEW → MASTERED`.

| Operación | Efecto |
| --- | --- |
| `completeLearning` | NEW/LEARNING → REVIEW, intervalo 1 día |
| `review(AGAIN)` | Intervalo 1 día, facilidad −0,20, repeticiones 0, fallos +1 |
| `review(HARD)` | Intervalo × 1,2, facilidad −0,15 |
| `review(GOOD)` | Intervalo × facilidad |
| `review(EASY)` | Facilidad +0,15; intervalo × facilidad × 1,3 |
| Límites | Siempre crece ≥ 1 día (salvo AGAIN); facilidad 1,3–3,5; intervalo ≤ 365 |
| Dominado | Intervalo ≥ 60 días. AGAIN sobre una tarjeta dominada la devuelve a REVIEW |

`NewVersePolicy`: meta semanal limitada a 1–5 (por defecto 2); con más de 20 repasos pendientes devuelve `TOO_MANY_PENDING_REVIEWS`.

### 7.2 Racha (`:domain:progression`)

- Hoy sin actividad no rompe la racha.
- Una congelación por semana (lunes a domingo) cubre un día fallado aislado.
- Dos días fallados seguidos rompen la racha.
- Si ayer se falló y hoy aún no hay actividad, ayer cuenta como congelado de forma provisional.

## 8. Inyección de dependencias (`:app/di`)

| Módulo Hilt | Provee |
| --- | --- |
| `DatabaseModule` | `PanopliaDatabase` (singleton, con `PanopliaMigrations.ALL`), `VerseDao`, `ReviewLogDao`, `ReadingLogDao` |
| `RepositoryModule` | `VerseRepository` → `RoomVerseRepository`, `ReviewLogRepository` → `RoomReviewLogRepository`, `ReadingRepository` → `RoomReadingRepository` |
| `DomainModule` | `Scheduler` (`Sm2Scheduler(Sm2Config())`), `NewVersePolicy`, `StreakCalculator` |
| `CommonModule` | `TimeProvider` → `SystemTimeProvider`, `DispatcherProvider` → `DefaultDispatcherProvider` |

Las implementaciones fuera de `:app` usan solo `@Inject constructor` (javax.inject), sin anotaciones de Hilt.

## 9. Sistema de build

- **Catálogo:** `gradle/libs.versions.toml`. Versiones: Gradle 8.14.3, AGP 8.13.2, Kotlin 2.2.21, KSP 2.2.21-2.0.5, Hilt 2.57.2, Room 2.7.2, Compose BOM 2025.10.01, compileSdk/targetSdk 36, minSdk 26, bytecode JVM 17.
- **Convention plugins** (`build-logic/convention`):

| Plugin | Aplica |
| --- | --- |
| `panoplia.jvm.library` | Kotlin JVM, JVM 17, JUnit, coroutines-test, Turbine |
| `panoplia.android.library` | Android library, Kotlin Android, SDKs, dependencias de prueba |
| `panoplia.android.compose` | Plugin de Compose, BOM, `ui`, `material3`, tooling |
| `panoplia.android.feature` | library + compose + hilt; `:core:model`, `:core:common`, `:core:ui`, lifecycle, `hilt-lifecycle-viewmodel-compose`, coroutines |
| `panoplia.android.application` | Android app, targetSdk |
| `panoplia.android.room` | Plugin Room, KSP, esquemas en `schemas/`, runtime, ktx, testing |
| `panoplia.hilt` | KSP + Hilt + compilador |

- **Accesores tipados:** `TYPESAFE_PROJECT_ACCESSORS` activo (`projects.core.model`).
- **SDK opcional:** sin Android SDK, `settings.gradle.kts` incluye solo los módulos JVM (D-004).

## 10. Pruebas

| Módulo | Pruebas | Herramientas |
| --- | --- | --- |
| `:domain:srs` | `Sm2SchedulerTest` (21), `NewVersePolicyTest` (5) | JUnit |
| `:domain:progression` | `StreakCalculatorTest` (10) | JUnit |
| `:core:database` | `VerseDaoTest` (3) | Robolectric, Room en memoria |
| `:feature:today` | `TodayViewModelTest` (2) | Repositorios falsos, coroutines-test, Turbine |
| `:tests:architecture` | `ModuleDependencyRulesTest` (9) | JUnit sobre archivos del repositorio |

Total: 50. Comando: `./gradlew test`.

## 11. Receta: añadir una feature nueva

1. Crear `feature/<nombre>/build.gradle.kts` con `alias(libs.plugins.panoplia.android.feature)` y `namespace = "com.panoplia.feature.<nombre>"`.
2. Declararla en `settings.gradle.kts` (bloque Android).
3. Si necesita datos nuevos: modelo e interfaz de repositorio en `:core:model`; entidad, DAO, migración e implementación en `:core:database`; `@Binds` en `RepositoryModule`.
4. Si genera progreso: emitir `ProgressEvent` por `ProgressEventSink`; no tocar el XP.
5. Si forma parte del circuito diario: implementar `CircuitStep` y registrarlo con multibinding en `:app`.
6. Exponer `XxxRoute` y conectarla en `PanopliaNavHost`; añadir `implementation(projects.feature.<nombre>)` en `:app`.
7. Pruebas de ViewModel con repositorios falsos. Ejecutar `./gradlew test` (incluye la prueba de arquitectura).
8. Actualizar este documento y `HANDOFF.md`.
