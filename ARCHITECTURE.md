# Arquitectura de Panoplia

> Documento vivo. Describe la arquitectura **tal como está implementada**. Se actualiza en cada cambio que añada, quite o reorganice módulos, interfaces, entidades o reglas. La especificación de producto está en [PANOPLIA_SPEC.md](PANOPLIA_SPEC.md), el registro de trabajo en [HANDOFF.md](HANDOFF.md) y las decisiones puntuales en [docs/decisions.md](docs/decisions.md).

Última actualización: 2026-12-24 (nuevo UI completo e ícono adaptativo de la app, D-069).

## 1. Principios

1. **Modularidad estricta.** Cada funcionalidad es un módulo Gradle con una frontera clara. Una feature se puede añadir, cambiar o quitar sin tocar las demás.
2. **Dominio puro.** Las reglas (repaso espaciado, ejercicios de recuerdo, plan de lectura, racha, meta semanal, XP, niveles y rango) son Kotlin sin Android, probadas con pruebas unitarias.
3. **Comunicación por contratos.** Los módulos se hablan mediante interfaces y eventos definidos en `:core:model`, nunca con referencias directas entre features.
4. **Un solo ensamblador.** `:app` es el único módulo que conoce las implementaciones concretas, las conecta con Hilt y decide la navegación entre features.
5. **Local y privado.** Sin red, cuentas ni analítica. Room (SQLite) es el único almacenamiento; el respaldo es un JSON que el usuario guarda donde quiera.
6. **Configuración, no constantes.** Los valores de balance (intervalos, metas, congelaciones, pasos de aprendizaje) viven en objetos `*Config` que se inyectan desde `:app`.

## 2. Mapa de módulos

```
panoplia_app/
├── app/                      :app
├── core/
│   ├── model/                :core:model          Kotlin puro
│   ├── common/               :core:common         Kotlin puro
│   ├── testing/              :core:testing        Kotlin puro (solo pruebas)
│   ├── database/             :core:database       Android (Room)
│   └── ui/                   :core:ui             Android (Compose)
├── domain/
│   ├── srs/                  :domain:srs          Kotlin puro
│   ├── reading/              :domain:reading      Kotlin puro
│   ├── monkmode/             :domain:monkmode     Kotlin puro
│   └── progression/          :domain:progression  Kotlin puro
├── feature/
│   ├── today/                :feature:today        Implementado
│   ├── reading/              :feature:reading      Implementado (Fase 1)
│   ├── memorization/         :feature:memorization Implementado (Fase 1)
│   ├── settings/             :feature:settings     Implementado (Fase 1)
│   ├── progress/             :feature:progress     Implementado (revisión semanal; calendario y estadísticas pendientes)
│   ├── prayer/               :feature:prayer       Implementado (registro básico)
│   ├── armor/                :feature:armor        Implementado (Fase 2)
│   ├── liferules/            :feature:liferules    Implementado (Fase 2)
│   └── monkmode/             :feature:monkmode     Implementado (Fase 1.5)
├── platform/
│   ├── notifications/        :platform:notifications Implementado (recordatorio diario y de la noche)
│   └── blocker/              :platform:blocker     Implementado (Fase 1.5)
├── tests/
│   └── architecture/         :tests:architecture   Kotlin puro (solo pruebas)
├── build-logic/              Convention plugins (build incluido)
├── gradle/libs.versions.toml Catálogo de versiones
└── docs/decisions.md
```

### 2.1 Responsabilidad de cada módulo

| Módulo | Tipo | Responsabilidad | Contenido actual |
| --- | --- | --- | --- |
| `:app` | Android app | Punto de entrada, navegación entre features, ensamblado de DI. Sin lógica de negocio. | `PanopliaApplication` (lanza `DailyReminder.keepInSync()`, `EveningReminder.keepInSync()`, `RecordDailyMissions.run()` y `RecordBlockFreeDays.run()`), `MainActivity` (`singleTop`; recibe el aviso de app bloqueada), `MainViewModel` (destino inicial y bloqueo activo), `navigation/PanopliaApp` (NavHost, barra inferior, snackbar), `di/` (`DatabaseModule`, `RepositoryModule`, `DomainModule`, `CommonModule`, `MonkModeModule`) |
| `:core:model` | JVM | Modelos, eventos, interfaces de repositorio y de extensión | Modelos: `Verse`, `VerseCategory`, `ArmorPieceId`, `Card` (con `learnedAt`), `CardStage`, `Grade`, `RecallMode`, `ReviewLog`, `ReadingLog`, `VerseWithCard`, `AppSettings`, `ReadingPlanConfig`, `ReadingPlanType`, `PrayerLog`, `MonkModeConfig`, `BlockRule`, `SiteRule`, `FocusSession`, `BlockAttempt`, `BlockTargetKind`, `LifeRule`, `PrayerRequest`, `GratitudeEntry`, `WeeklyEntry`, `ServiceKind`. `event/`: `ProgressEvent`, `ProgressEventSink`. `extension/`: `CircuitStep`, `BlockerController`, `InstalledApp`, `LockState`, `VerseSource`. `repository/`: `PrayerRepository`, `MonkModeRepository`, `ProgressEventRepository`, `LifeRuleRepository`, `PrayerJournalRepository`, `WeeklyEntryRepository`, `VerseRepository`, `ReviewLogRepository`, `ReadingRepository`, `SettingsRepository`, `WeeklyGoalRepository`, `BackupRepository` + `InvalidBackupException` |
| `:core:common` | JVM | Utilidades transversales inyectables | `TimeProvider` / `SystemTimeProvider` (`observeToday()` y `observeMinute()` emiten al cambiar el día o el minuto), `stopwatch()`, `localNow()`, `DispatcherProvider` / `DefaultDispatcherProvider`, `LocalDate.weekStart()` / `weekEnd()` (semanas de lunes a domingo) |
| `:core:testing` | JVM | Dobles de prueba compartidos por las features | `FakeVerseRepository`, `FakeReadingRepository`, `FakeSettingsRepository`, `FakeWeeklyGoalRepository`, `FakeReviewLogRepository`, `FakeBackupRepository`, `FakePrayerRepository`, `FakeMonkModeRepository`, `FakeProgressEventRepository`, `FakeLifeRuleRepository`, `FakePrayerJournalRepository`, `FakeWeeklyEntryRepository`, `TestDispatcherProvider`, `FakeCircuitStep`, `FakeBlockerController`, `FakeProgressEventSink`, `FixedTimeProvider`, `MainDispatcherRule` |
| `:core:database` | Android lib | Room, implementaciones de repositorio, respaldo JSON | `PanopliaDatabase` (v9), `PanopliaMigrations`, 20 entidades + `VerseWithCardRelation`, 12 DAOs, `Mappers.kt`, `repository/` (`RoomVerseRepository`, `RoomReviewLogRepository`, `RoomReadingRepository`, `RoomSettingsRepository`, `RoomWeeklyGoalRepository`, `RoomPrayerRepository`, `RoomMonkModeRepository`, `RoomProgressEventSink`, `RoomProgressEventRepository`, `RoomLifeRuleRepository`, `RoomPrayerJournalRepository`, `RoomWeeklyEntryRepository`), `backup/` (`BackupFormat.kt`, `RoomBackupRepository`) |
| `:core:ui` | Android lib + Compose | Sistema de diseño (RPG oscuro y dorado, `ref_assets/panoplia_ui_design_system.md`, D-065) y componentes reutilizables | `PanopliaTheme`, `PanopliaVisualStyle` (`SOLO_LEVELING` = oscuro y dorado, el de la app; `SOBER` como alternativa), `PanopliaPalette` (tokens), `PanopliaTypography`, `PanopliaShapes`, `PanopliaSpacing`, `PanopliaIcons` (único punto de acceso a los íconos), `ArmorPieceIcons` (las siete piezas, dibujadas a mano, D-066); `RingedAvatar` (retrato del caballero en anillo de avance), `RankMedallion`, `Stepper`, `ChoiceChip`, `PanopliaTextField`, `IconBadge`, `CompactPrimaryButton`, `InfoCard` (`PanopliaCard`, variante destacada), `PrimaryButton`, `SecondaryButton`, `XpProgressBar`, `TagChip`, `MissionCard` (estado activo), `StatPill`, `CompletionIndicator`, `ScreenHeader`, `SectionHeader`, `TimerCard`, `TimeSelectDialog`, `formatDate()` / `rememberAppLocale()` |
| `:domain:srs` | JVM | Repaso espaciado, control de carga, ejercicios de recuerdo | `Scheduler`, `Sm2Scheduler`, `Sm2Config`, `isDue()`, `becameMastered()`; `NewVersePolicy`, `NewVersePolicyConfig`, `NewVerseDecision`; `ObserveWeeklyGoalStatus` + `WeeklyGoalStatus`; `recall/`: `VerseTokens`, `ClozeGenerator`, `ClozeSegment`, `FirstLetters`, `TextComparator`, `ComparisonResult`, `WordStatus`, `LearningStep`, `LearningConfig`, `RecallModePicker` |
| `:domain:reading` | JVM | Plan de lectura | `BibleBooks` (66 libros, 1189 capítulos), `BibleBook`, `ChapterRef`, `ReadingPlanner`, `PlanSuggestion`, `PassageRange` |
| `:domain:monkmode` | JVM | Cuándo hay bloqueo y qué se bloquea | `BlockPolicy` (apps y sitios), `BlockReason` (`MorningLock`, `Schedule`, `Focus`), `ObserveLockStatus`, `LockStatus`, `CircuitStepStatus`, `SiteMatcher`, `ObserveFocusSession`, `RecordBlockFreeDays` |
| `:domain:progression` | JVM | Racha, XP, niveles y rango | `StreakCalculator`, `StreakConfig`, `Streak`; `XpRules`, `XpCalculator`, `XpAward`, `XpSource`, `LevelCurve`, `LevelProgress`, `Rank`, `ArmorPieces`, `ObserveArmorStatus`, `ArmorStatus`, `PieceStatus`, `RecordDailyMissions` (bonus de misiones, D-047) |
| `:feature:today` | Android feature | Pantalla Hoy, misiones del día, siguiente paso, resumen de la armadura, cierre del día y estado de la semana | `todayScreen()`, `TODAY_ROUTE`, `TodayRoute`, `TodayScreen`, `TodayViewModel`, `TodayUiState`, `TodayAction`, `ObserveTodayUseCase`, `TodaySummary` |
| `:feature:reading` | Android feature | Lectura diaria con plan, temporizador y nota | `readingScreen()`, `READING_ROUTE`, `ReadingRoute`, `ReadingScreen`, `ReadingViewModel`, `ReadingUiState` |
| `:feature:memorization` | Android feature | Biblioteca, editor, aprendizaje y repaso | `memorizationGraph()`, `MemorizationDestinations`, `navigateToReview/VerseEditor/Learn`; `library/`, `editor/`, `learn/` (`CompleteLearningUseCase`), `review/` (`GradeReviewUseCase`), `common/` (etiquetas, `ComparisonText`) |
| `:feature:settings` | Android feature | Ajustes, respaldo y flujo de primera vez (incluye las primeras reglas de vida) | `settingsScreen()`, `onboardingScreen()`, `SETTINGS_ROUTE`, `ONBOARDING_ROUTE`, `SettingsViewModel`, `OnboardingViewModel`, `PlanPicker`, `GoalStepper`, `PlanRules` |
| `:feature:prayer` | Android feature | Registro de oración con temporizador y nota; diario con peticiones, gratitud e historial | `prayerScreen(navController, onBack)`, `PRAYER_ROUTE`, `PRAYER_JOURNAL_ROUTE`, `PrayerViewModel`, `PrayerJournalViewModel`, `JournalTab`, `PrayerCircuitStep` |
| `:feature:monkmode` | Android feature | Circuito, salida de emergencia, pantalla de app o sitio en pausa y ajustes (sesión de enfoque, apps y sitios por horario) | `monkModeGraph()`, `MonkModeDestinations`, `CircuitViewModel`, `MonkModeViewModel` |
| `:feature:armor` | Android feature | Rango, siete piezas con nivel y últimas 5 actividades con XP | `armorScreen()`, `ARMOR_ROUTE`, `ArmorViewModel`, `ArmorUiState`, `ArmorScreen`, `ArmorLabels.kt` (textos de piezas y orígenes) |
| `:feature:liferules` | Android feature | Editar reglas de vida y cierre del día (check-in) | `lifeRulesGraph()`, `LifeRulesDestinations`, `navigateToLifeRules/CheckIn`, `LifeRulesViewModel`, `CheckInViewModel` |
| `:feature:progress` | Android feature | Revisión semanal (sección 7): resumen (versículos contra la meta, retención, pieza más fuerte y más débil), acción de servicio, reflexión, intentos de abrir lo bloqueado y plan de la próxima semana (meta y versículos). El calendario de constancia y las estadísticas quedan pendientes | `weekScreen()`, `WEEK_ROUTE`, `WeekViewModel`, `WeekUiState`, `AttemptCount`, `PieceWeek`, `NextWeekPlan`, `PlanCandidate` |
| `:platform:notifications` | Android lib + Hilt | Recordatorio diario y recordatorio de la noche (cierre del día y revisión del domingo, D-063): alarmas exactas independientes, notificaciones y reprogramación tras reiniciar. | `DailyReminder`, `EveningReminder`, `scheduleDailyAlarm`, `ReminderNotifier`, `ReminderAlarmReceiver`, `EveningAlarmReceiver`, `ReminderRescheduleReceiver` |
| `:platform:blocker` | Android lib + Hilt | Detecta la app en pantalla (y en los navegadores, la dirección), trae Panoplia al frente si está bloqueada y registra los intentos | `BlockerAccessibilityService`, `BrowserAddressBar` (ids de la barra de cada navegador, D-058), `EssentialPackages` (lo que nunca se bloquea), `AndroidBlockerController`, `BlockedApp` |
| `:tests:architecture` | JVM | Verificación automática de las reglas de dependencia | `ModuleDependencyRulesTest` |

### 2.2 Grafo de dependencias actual

```mermaid
graph TD
    app[":app"]
    today[":feature:today"]
    reading[":feature:reading"]
    memo[":feature:memorization"]
    settings[":feature:settings"]
    db[":core:database"]
    ui[":core:ui"]
    model[":core:model"]
    common[":core:common"]
    srs[":domain:srs"]
    dreading[":domain:reading"]
    prog[":domain:progression"]

    app --> today
    app --> reading
    app --> memo
    app --> settings
    app --> notif[":platform:notifications"]
    app --> blocker[":platform:blocker"]
    app --> prayer[":feature:prayer"]
    app --> monk[":feature:monkmode"]
    app --> armor[":feature:armor"]
    app --> rules[":feature:liferules"]
    app --> progress[":feature:progress"]
    app --> dmonk[":domain:monkmode"]
    app --> db
    app --> srs
    app --> dreading
    app --> prog

    today --> prog
    armor --> prog
    rules --> prog
    progress --> srs
    armor --> ui
    today --> srs
    reading --> dreading
    reading & prayer & monk --> dmonk
    prayer & monk --> ui
    prayer & monk --> model
    prayer & monk --> common
    memo --> srs
    settings --> dreading
    settings --> srs

    today & reading & memo & settings --> ui
    today & reading & memo & settings --> model
    today & reading & memo & settings --> common

    notif --> model
    notif --> common
    blocker --> dmonk
    blocker --> model
    blocker --> common
    dmonk --> model
    dmonk --> common
    db --> model
    srs --> model
    srs --> common
    dreading --> model
    prog --> model
    prog --> common
```

No se dibujan: `:core:testing` (solo `testImplementation` de las features y de `:app`). `:feature:armor` también recibe `:core:model` y `:core:common` del convention plugin.

## 3. Reglas de dependencia (permanentes)

| # | Regla | Cómo se hace cumplir |
| --- | --- | --- |
| 1 | `:feature:*` solo depende de `:core:*` y `:domain:*`. Nunca de otro `:feature:*`. | `ModuleDependencyRulesTest` |
| 2 | `:domain:*` es Kotlin puro: sin plugins ni imports de Android, Room, Compose, Hilt, Dagger o KSP. Solo puede depender de `:core:model`, `:core:common` y otros `:domain:*`. `javax.inject.Inject` está permitido (D-016). | `ModuleDependencyRulesTest` |
| 3 | `:core:model` y `:core:common` no usan Android. | `ModuleDependencyRulesTest` |
| 4 | `:core:*` no depende de `:feature:*`, `:platform:*` ni `:app`. | `ModuleDependencyRulesTest` |
| 5 | Solo `:app` depende de `:platform:*`. Las features usan `BlockerController`. | `ModuleDependencyRulesTest` |
| 6 | Todo módulo en disco está declarado en `settings.gradle.kts`. | `ModuleDependencyRulesTest` |
| 7 | Solo `:app` conoce implementaciones concretas y declara módulos Hilt de enlace. | Revisión de código |
| 8 | Una feature solo navega dentro de su propio grafo; lo que cruza features es un callback que resuelve `:app`. | Revisión de código |
| 9 | Ningún recurso (string, plurals, color…) se define con el mismo nombre en dos módulos; los genéricos llevan el prefijo del módulo (`settings_action_back`). | `ModuleDependencyRulesTest` |

La prueba lee los `build.gradle.kts` y reconoce `project(":a:b")` y los accesores `projects.a.b`. Las dependencias que añaden los convention plugins (feature → core) no aparecen en esos archivos y están permitidas por diseño. Si una regla falla, la solución es mover la abstracción a `:core:model` (interfaz o evento) o a un caso de uso de `:domain:*`, no relajar la regla.

## 4. Mecanismos de extensión

| Mecanismo | Contrato | Productor | Consumidor | Estado |
| --- | --- | --- | --- | --- |
| Eventos de progreso | `ProgressEvent` (`ReadingCompleted`, `ReviewGraded`, `VerseLearned`, `VerseMastered`, `PrayerLogged`, `PrayerAnswered`, `GratitudeLogged`, `ServiceActionDone`, `WeeklyReflectionWritten`, `BlockFreeDay`, `LifeRulesCheckedIn`, `DailyMissionsCompleted`), `ProgressEventSink` (escribir), `ProgressEventRepository` (leer) | Leer (`ReadingCompleted`), Memorizar (`VerseLearned`, `ReviewGraded`, `VerseMastered`), Orar (`PrayerLogged`), Diario de oración (`PrayerAnswered`, `GratitudeLogged`), Esta semana (`ServiceActionDone`, `WeeklyReflectionWritten`), `RecordBlockFreeDays` (`BlockFreeDay`), Cierre del día (`LifeRulesCheckedIn`), `RecordDailyMissions` (`DailyMissionsCompleted`) | `RoomProgressEventSink` → tabla `progress_events` → `RoomProgressEventRepository` → `ObserveArmorStatus` (XP) | Implementado |
| Reglas de XP | `XpRules` (datos, inyectados en `XpCalculator` desde `DomainModule`) | `:app` | `:domain:progression` | Implementado. El XP se recalcula siempre desde los eventos (D-043) |
| Circuito del día | `CircuitStep` | Cada feature (multibinding en `:app`) | `ObserveLockStatus`, `RecordDailyMissions` | Implementado: `ReadingCircuitStep`, `PrayerCircuitStep`, `ReviewCircuitStep`. `:app` pone nombre y destino a cada paso |
| Recordatorios | `AppSettings.reminder` (`ReminderConfig`), `AppSettings.eveningReminder` (`EveningReminderConfig`) | Ajustes los guarda | `DailyReminder.keepInSync()` y `EveningReminder.keepInSync()`, lanzados por `PanopliaApplication`, programan cada alarma | Implementado |
| Bloqueo | `BlockerController` (permiso y apps instaladas) | `:platform:blocker` | `:feature:monkmode`, `RecordBlockFreeDays` | Implementado (apps, sitios, sesiones de enfoque, intentos) |
| Piezas de la armadura | `ArmorPieceId` (value class), `ArmorPieces.ALL` (orden) | Datos | Progresión, Armadura | Implementado; los textos de cada pieza viven en `:feature:armor` (`ArmorLabels.kt`) |
| Fuente de texto bíblico | `VerseSource` | — | Memorización | Contrato definido; la Fase 1 usa entrada manual directa en el editor |
| Tema visual | `PanopliaVisualStyle`, `PanopliaPalette`, `PanopliaIcons` | `:core:ui` | Toda la UI | Implementado; la app usa `SOLO_LEVELING` (oscuro y dorado, D-065). Las pantallas se ajustan a los mock-ups de `ref_assets/` por bloques: hechas Hoy, Leer, Memorizar (D-066), Armadura y Ajustes (D-067) y el resto con los mismos componentes (D-068). Las features no usan botones, campos, chips ni barras de Material directamente |
| Algoritmo de repaso | `Scheduler` | `Sm2Scheduler` | `CompleteLearningUseCase`, `GradeReviewUseCase` | Implementado |
| Plan de lectura | `ReadingPlanConfig` + `ReadingPlanner` | `:domain:reading` | Leer, Ajustes | Implementado |

## 5. Patrón dentro de cada feature

Flujo unidireccional:

```
UI (Compose)  →  ViewModel  →  UseCase  →  Repository (interfaz en :core:model)
   ↑ StateFlow<UiState>                       ↓ implementación en :core:database, enlazada en :app
```

- **Navegación.** La feature expone constantes de ruta y una extensión `NavGraphBuilder.xxxScreen(callbacks…)` o `xxxGraph(navController)`. Dentro de su grafo navega libremente; hacia fuera solo llama callbacks que `:app` conecta en `PanopliaApp`.
- **Route + Screen.** `XxxRoute` obtiene el ViewModel con `hiltViewModel()` (`androidx.hilt.lifecycle.viewmodel.compose`) y recoge el estado con `collectAsStateWithLifecycle()`. `XxxScreen` es sin estado (recibe `UiState` y lambdas) y tiene `@Preview` cuando aporta.
- **Estado.** Un único objeto inmutable expuesto como `StateFlow`: `sealed interface` con `Loading`/`Ready`, o `data class` con `loading`. Los argumentos de ruta llegan por `SavedStateHandle`.
- **Eventos de una vez** (navegar tras guardar, mensajes): campo en el estado (`event`, `message`) que la pantalla consume con `LaunchedEffect` y luego avisa al ViewModel (`onEventHandled()`, `onMessageShown()`).
- **Fecha de hoy.** El estado que depende del día usa `timeProvider.observeToday().flatMapLatest { … }`; al guardar se usa `timeProvider.today()`. No se guarda la fecha en un campo del ViewModel.
- **UseCase.** Clase con `@Inject constructor` y `operator fun invoke()`. Si dos features lo necesitan, va a `:domain:*` (D-016).
- **E/S de Android en UI.** Lo que necesita `Context` o `ActivityResult` (archivos del respaldo) se hace en el `Route`; el ViewModel recibe y entrega texto.
- **Textos.** En `res/values/strings.xml` del módulo (español), con `plurals` cuando hay cantidades. Nombres únicos en todo el proyecto: los genéricos llevan el prefijo del módulo (regla 9). Fechas siempre con `formatDate()` de `:core:ui`.
- **Pruebas.** ViewModels y casos de uso con los dobles de `:core:testing` y `MainDispatcherRule`; Turbine para flujos.

### 5.1 Flujo de navegación

```mermaid
graph LR
    start{{"¿Primera vez?"}} -->|sí| onboarding["onboarding (Ajustes)"]
    start -->|no| today["today"]
    onboarding -->|terminar| today
    onboarding -->|y abre| editor["memorization/editor (learnAfterSave)"]
    editor -->|guardar| learn["memorization/learn/{id}"]
    today -->|Leer| reading["reading"]
    today -->|Repasar| review["memorization/review"]
    today -->|Orar| prayer["prayer"]
    prayer --> journal["prayer/journal"]
    today -->|Rango| armor["armor"]
    today -->|Cierre| checkin["liferules/checkin"]
    today -->|Semana| week["progress/week"]
    settings -->|Reglas| manage["liferules/manage"]
    checkin --> manage
    settings["settings"] --> monk["monkmode"]
    lock{{"Bloqueo matutino"}} --> circuit["monkmode/circuit"]
    circuit --> reading
    circuit --> prayer
    circuit --> review
    rule{{"App bloqueada por horario"}} --> blocked["monkmode/blocked/…"]
    today -->|Versículo nuevo| library["memorization"]
    library --> editor
    library --> learn
    library --> review
```

Barra inferior (oculta en primera vez, editor, aprendizaje, repaso y Modo Monje): Hoy, Leer, Memorizar, Armadura, Ajustes. Entre pestañas se guarda y restaura la pila de cada una; desde una pantalla que no es pestaña (Orar), tocar una pestaña que ya está en la pila vuelve a ella (D-045). Con el bloqueo activo, todas las pantallas menos el circuito muestran una barra que lleva a él.

## 6. Capa de datos

### 6.1 Base de datos (`PanopliaDatabase`, versión 8)

| Tabla | Entidad | Columnas | Relaciones e índices | Desde |
| --- | --- | --- | --- | --- |
| `verses` | `VerseEntity` | `id`, `reference`, `text`, `version`, `category`, `armor_piece_id`, `created_at` | — | v1 |
| `cards` | `CardEntity` | `id`, `verse_id`, `stage`, `due_date`, `interval_days`, `ease_factor`, `repetitions`, `lapses`, `learned_at` | FK `verse_id` → `verses.id` (CASCADE); índices: único `verse_id`, `due_date`, `learned_at` | v1 (`learned_at` v2) |
| `review_logs` | `ReviewLogEntity` | `id`, `card_id`, `reviewed_at`, `grade`, `recall_mode`, `duration_millis` | FK `card_id` → `cards.id` (CASCADE); índice `card_id` | v1 |
| `reading_logs` | `ReadingLogEntity` | `id`, `date`, `passage`, `minutes`, `note` | índice `date` | v1 |
| `settings` | `SettingsEntity` | `id` (=1), `bible_version`, `plan_type`, `plan_book_id`, `plan_start_date`, `weekly_goal_default`, `onboarding_completed`, `reminder_enabled`, `reminder_minute_of_day`, `reminder_habit`, `evening_reminder_enabled`, `evening_reminder_minute_of_day` | fila única | v2 (`reminder_*` v3, `evening_reminder_*` v9) |
| `weekly_goals` | `WeeklyGoalEntity` | `week_start` (PK, lunes), `target`, `service_action_done` (sin uso, D-054) | fila = meta fijada para esa semana | v2 |
| `progress_events` | `ProgressEventEntity` | `id`, `date`, `type`, `verse_id`, `minutes`, `grade`, `has_note`, `armor_piece_id`, `kept_count`, `rule_count`, `on_time`, `request_id`, `created_at` | índice `date`; solo se agrega | v2 (`kept_count`, `rule_count`, `on_time` v5; `request_id` v6) |
| `prayer_logs` | `PrayerLogEntity` | registro de oración: fecha, minutos y nota | índice `date` | v4 |
| `monk_mode` | `MonkModeEntity` | horario del bloqueo, mínimos y apps permitidas | fila única | v4 |
| `block_rules` | `BlockRuleEntity` | app, horario, días y si está activa | — | v4 |
| `emergency_exits` | `EmergencyExitEntity` | día e instante de la salida de emergencia | una por día | v4 |
| `site_rules` | `SiteRuleEntity` | `id`, `domain`, `start_minute`, `end_minute`, `days_mask`, `enabled` | — | v8 |
| `focus_sessions` | `FocusSessionEntity` | `id`, `started_at`, `ends_at` | se usa la de `ends_at` más reciente | v8 |
| `block_attempts` | `BlockAttemptEntity` | `id`, `date`, `at`, `target`, `kind` | índice `date` | v8 |
| `planned_verses` | `PlannedVerseEntity` | `week_start`, `verse_id`, `position` | PK (`week_start`, `verse_id`); FK `verse_id` → `verses.id` (CASCADE); índice `verse_id` | v9 |
| `life_rules` | `LifeRuleEntity` | `id`, `text`, `active`, `position`, `created_at` | quitar = `active = 0` | v5 |
| `prayer_requests` | `PrayerRequestEntity` | `id`, `text`, `created_on`, `answered_on`, `answer_note`, `archived` | quitar = `archived = 1` | v6 |
| `gratitude_entries` | `GratitudeEntryEntity` | `id`, `date`, `text` | índice `date` | v6 |
| `weekly_entries` | `WeeklyEntryEntity` | `week_start` (PK, lunes), `service_kind`, `service_note`, `service_done_on`, `reflection`, `reflection_on` | — | v7 |
| `rule_checks` | `RuleCheckEntity` | `date`, `rule_id`, `kept` | PK (`date`, `rule_id`); FK `rule_id` → `life_rules.id` (CASCADE) | v5 |

Todas las entidades del spec existen. `HabitRule`/`HabitCheck` se llaman `life_rules`/`rule_checks`; `XpEvent` no existe (D-043). `XpEvent` no se creará: el XP se calcula desde `progress_events` (D-043).

Historial de migraciones: v1 → v2 `AutoMigration` (añade `cards.learned_at` y las tres tablas nuevas); v2 → v3 `AutoMigration` (añade `settings.reminder_*`); v3 → v4 `AutoMigration` (cuatro tablas del Modo Monje y oración); v4 → v5 `AutoMigration` (reglas de vida y columnas nuevas de `progress_events`); v5 → v6 `AutoMigration` (diario de oración y `progress_events.request_id`); v6 → v7 `AutoMigration` (`weekly_entries`); v7 → v8 `AutoMigration` (`site_rules`, `focus_sessions`, `block_attempts`); v8 → v9 `AutoMigration` (`planned_verses` y `settings.evening_reminder_*`). Todas probadas en `MigrationTest`.

### 6.2 Convenciones

- Enums guardados por nombre; si no se reconoce al leer, se usa uno por defecto (`enumValueOrDefault`).
- Fechas de calendario como `epochDay`; instantes como milisegundos.
- Un versículo tiene exactamente una tarjeta: `VerseDao.insertVerseWithCard` las crea en una transacción.
- Las entidades no salen de `:core:database`: los repositorios devuelven modelos de `:core:model` (`Mappers.kt`).
- Las operaciones de leer y escribir en un paso (ajustes, meta semanal) usan `db.withTransaction`.
- Esquemas exportados en `core/database/schemas/` (se suben al repositorio). Una regla en `core/database/build.gradle.kts` hace que los assets de prueba se copien después de `copyRoomSchemas`.
- Migraciones: subir `PanopliaDatabase.VERSION`; `AutoMigration` si Room puede deducirla, si no `Migration` en `PanopliaMigrations.ALL`; siempre con prueba. Prohibido `fallbackToDestructiveMigration`.

### 6.3 Respaldo JSON

- Formato `{"format": "panoplia-backup", "version": 1, "exportedAtEpochMillis", "settings", "verses", "cards", "reviewLogs", "readingLogs", "weeklyGoals", "progressEvents"}`, más oración, Modo Monje, reglas de vida (`lifeRules`, `ruleChecks`) diario de oración (`prayerRequests`, `gratitudeEntries`) semanas (`weeklyEntries`) y Modo Monje web (`siteRules`, `focusSessions`, `blockAttempts`; opcionales: los respaldos anteriores se importan igual).
- DTOs propios (`BackupFormat.kt`), independientes de las entidades. Campos nuevos siempre opcionales; un cambio incompatible sube `version`.
- Importar: valida formato, versión (≤ la actual) y claves foráneas; luego borra y reinserta todo en una transacción. Si algo falla, lanza `InvalidBackupException` y no cambia nada.

## 7. Dominio

### 7.1 Repaso espaciado (`:domain:srs`)

Etapas: `NEW → LEARNING → REVIEW → MASTERED`.

| Operación | Efecto |
| --- | --- |
| `completeLearning` | NEW/LEARNING → REVIEW, intervalo 1 día |
| `review(AGAIN)` | Intervalo 1 día, facilidad −0,20, repeticiones 0, fallos +1 |
| `review(HARD)` | Intervalo × 1,2, facilidad −0,15 |
| `review(GOOD)` | Intervalo × facilidad (al menos Difícil + 1) |
| `review(EASY)` | Facilidad +0,15; intervalo × facilidad × 1,3 (al menos Bien + 1) |
| Límites | Siempre crece ≥ 1 día (salvo AGAIN); Difícil < Bien < Fácil; facilidad 1,3–3,5; intervalo ≤ 365 |
| Dominado | Intervalo ≥ 60 días. AGAIN sobre una tarjeta dominada la devuelve a REVIEW |

- `NewVersePolicy`: meta 1–5 (por defecto 2); con más de 20 repasos pendientes devuelve `TOO_MANY_PENDING_REVIEWS`; con la meta cumplida, `WEEKLY_GOAL_REACHED`.
- `ObserveWeeklyGoalStatus`: meta de la semana (o la de los ajustes), aprendidos esta semana (`learned_at`), repasos pendientes y decisión.

### 7.2 Ejercicios de recuerdo (`:domain:srs/recall`)

| Pieza | Comportamiento |
| --- | --- |
| `VerseTokens` | Separa palabras (letras, números, apóstrofos) y separadores sin perder texto; `normalize` quita mayúsculas y tildes |
| `ClozeGenerator` | Oculta una de cada N palabras (4 → 25 %, 2 → 50 %) con desplazamiento; siempre al menos una; `isCorrect` ignora mayúsculas y tildes |
| `FirstLetters` | Primera letra de cada palabra, conservando la puntuación |
| `TextComparator` | Alineación por subsecuencia común más larga; estados `CORRECT`, `TYPO` (1 error en palabras de 5+ letras), `MISSING`; palabras de más restan 0,5; `accuracy` de 0 a 1 |
| `LearningStep` | `READ_ALOUD` (×3), `CLOZE_25`, `CLOZE_50`, `FIRST_LETTERS`, `WRITE_FROM_MEMORY` |
| `RecallModePicker` | Texto → referencia una de cada tres veces con 2+ repasos; si no, referencia → texto |

### 7.3 Plan de lectura (`:domain:reading`)

- Libre: sin sugerencia. Por libro: un capítulo por día de avance. Biblia en un año: los 1189 capítulos en 365 porciones contiguas de 3 o 4 capítulos.
- El avance es el número de días con lectura desde el inicio del plan, sin contar hoy (D-022).

### 7.4 Racha (`:domain:progression`)

- Hoy sin actividad no rompe la racha.
- Una congelación por semana (lunes a domingo) cubre un día fallado aislado.
- Dos días fallados seguidos rompen la racha.
- Si ayer se falló y hoy aún no hay actividad, ayer cuenta como congelado de forma provisional.

### 7.5 XP, niveles y rango (`:domain:progression`)

| Evento | XP (valores de `XpRules`) | Pieza |
| --- | --- | --- |
| Lectura (primera del día) | 20; +5 si alguna del día lleva nota | Cinturón |
| Racha de lectura en múltiplo de 7 días seguidos | 30 | Cinturón |
| Repaso Difícil, Bien o Fácil | 5 (Otra vez: 0) | Espada |
| Versículo aprendido | 30 | Espada |
| Versículo dominado | 100 a la Espada y 100 a la pieza de su categoría (sin duplicar) | Espada + pieza |
| Oración | 2 por minuto, máximo 60 por día | Oración |
| Check-in de reglas de vida (el último del día) | 10 por regla cumplida, máximo 30 | Coraza |
| Petición respondida (una vez por petición) | 20 | Escudo |
| Entrada de gratitud | 5, hasta 3 entradas por día | Escudo |
| Acción de servicio (una por semana) | 40 | Calzado |
| Reflexión semanal (una por semana) | 40 | Yelmo |
| Día sin intentos de abrir lo bloqueado (D-060) | 15 | Coraza |
| Tres misiones del día (una vez por día) | 10 a cada pieza | Cinturón, Espada, Oración |
| Misiones antes de la hora límite del Modo Monje | 15 a cada pieza | Cinturón, Oración |

- `XpCalculator.awards(events)` es una función pura: mismo registro y mismas reglas, mismo resultado (D-043).
- `LevelCurve`: del nivel n al n+1 cuestan `100 × n` XP; todas las piezas empiezan en nivel 1.
- `Rank`: nivel promedio de las siete piezas, redondeado hacia abajo. E 1-4, D 5-9, C 10-14, B 15-19, A 20-29, S 30+.
- `ObserveArmorStatus`: piezas en el orden de Efesios, rango, XP total, XP de hoy y las últimas 5 actividades con XP (`ArmorStatus.HISTORY_SIZE`). Corre en `dispatchers.default`, fuera del hilo de la interfaz (D-057).
- `RecordDailyMissions` emite `DailyMissionsCompleted` la primera vez del día que todos los `CircuitStep` están hechos (D-047).

### 7.6 Modo Monje (`:domain:monkmode`)

| Estado | Cuándo |
| --- | --- |
| `IDLE` | Desactivado, o fuera de la ventana entre inicio y hora límite |
| `LOCKED` | Dentro de la ventana, con pasos pendientes y sin salida de emergencia |
| `UNLOCKED` | Dentro de la ventana, con todo hecho o con salida de emergencia |

- El estado se calcula siempre; no se guarda (D-036).
- `reasonToBlock`: las esenciales nunca se bloquean. Con `LOCKED` se bloquea todo salvo las permitidas. Los horarios se aplican siempre y pueden cruzar la medianoche.
- Con una sesión de enfoque activa se bloquea toda la lista de apps y sitios (D-059).
- Sitios: en los navegadores conocidos se lee la barra de direcciones; `SiteMatcher` reconoce el dominio y sus subdominios (D-058).
- El servicio comprueba al cambiar de app, al cambiar algo dentro del navegador (700 ms después), cada minuto y cuando cambian los datos. Cada bloqueo registra un intento (uno por objetivo y minuto).

## 8. Inyección de dependencias (`:app/di`)

| Módulo Hilt | Provee |
| --- | --- |
| `DatabaseModule` | `PanopliaDatabase` (singleton, con `PanopliaMigrations.ALL`), `VerseDao`, `ReviewLogDao`, `ReadingLogDao`, `PrayerLogDao`, `PrayerJournalDao`, `ProgressEventDao` |
| `RepositoryModule` | `LifeRuleRepository`, `PrayerJournalRepository`, `WeeklyEntryRepository`, `VerseRepository`, `ReviewLogRepository`, `ReadingRepository`, `SettingsRepository`, `WeeklyGoalRepository`, `PrayerRepository`, `MonkModeRepository`, `BackupRepository`, `ProgressEventSink`, `ProgressEventRepository` → sus implementaciones `Room*` |
| `DomainModule` | `Scheduler` (`Sm2Scheduler(Sm2Config())`), `NewVersePolicy`, `StreakCalculator`, `XpCalculator(XpRules())`, `LevelCurve()`, `ReadingPlanner(365)`, `LearningConfig` |
| `MonkModeModule` | `BlockerController` → `AndroidBlockerController`; los tres `CircuitStep` con `@IntoSet` |
| `CommonModule` | `TimeProvider` → `SystemTimeProvider`, `DispatcherProvider` → `DefaultDispatcherProvider` |

Las implementaciones fuera de `:app` usan solo `@Inject constructor` (javax.inject). `RoomSettingsRepository`, `RoomWeeklyGoalRepository` y `RoomBackupRepository` reciben la `PanopliaDatabase` para usar transacciones.

## 9. Sistema de build

- **Catálogo:** `gradle/libs.versions.toml`. Gradle 8.14.3, AGP 8.13.2, Kotlin 2.2.21, KSP 2.2.21-2.0.5, Hilt 2.57.2, Room 2.7.2, Compose BOM 2025.10.01, kotlinx.serialization 1.9.0, compileSdk/targetSdk 36, minSdk 26, bytecode JVM 17.
- **Convention plugins** (`build-logic/convention`):

| Plugin | Aplica |
| --- | --- |
| `panoplia.jvm.library` | Kotlin JVM, JVM 17, JUnit, coroutines-test, Turbine |
| `panoplia.android.library` | Android library, Kotlin Android, SDKs, dependencias de prueba |
| `panoplia.android.compose` | Plugin de Compose, BOM, `ui`, `material3`, tooling |
| `panoplia.android.feature` | library + compose + hilt; `:core:model`, `:core:common`, `:core:ui`, lifecycle, `hilt-lifecycle-viewmodel-compose`, `navigation-compose`, coroutines; `testImplementation(:core:testing)` |
| `panoplia.android.application` | Android app, targetSdk |
| `panoplia.android.room` | Plugin Room, KSP, esquemas en `schemas/`, runtime, ktx, testing |
| `panoplia.hilt` | KSP + Hilt + compilador |

- **Accesores tipados:** `TYPESAFE_PROJECT_ACCESSORS` (`projects.core.model`).
- **SDK opcional:** sin Android SDK, `settings.gradle.kts` incluye solo los módulos JVM (D-004).

## 10. Pruebas

| Módulo | Pruebas | Herramientas |
| --- | --- | --- |
| `:domain:srs` | `Sm2SchedulerTest` (23), `NewVersePolicyTest` (5), `ObserveWeeklyGoalStatusTest` (4), `RetentionTest` (2), `recall/RecallTest` (19) | JUnit, coroutines-test |
| `:domain:reading` | `ReadingPlannerTest` (7) | JUnit |
| `:domain:monkmode` | `MonkModeTest` (10), `SiteMatcherTest` (2), `FocusAndSitesPolicyTest` (2), `ObserveFocusSessionTest` (1), `RecordBlockFreeDaysTest` (2) | coroutines-test |
| `:domain:progression` | `StreakCalculatorTest` (10), `XpCalculatorTest` (8), `XpBlock2Test` (3), `XpBlock3Test` (2), `XpBlock4Test` (2), `XpPhase25Test` (1), `LevelsTest` (2), `ObserveArmorStatusTest` (4), `RecordDailyMissionsTest` (3) | JUnit, Turbine, coroutines-test |
| `:core:common` | `TimeProviderTest` (1) | Turbine |
| `:platform:notifications` | `DailyReminderTest` (8), `EveningReminderTest` (6) | Robolectric, `:core:testing` |
| `:core:database` | `VerseDaoTest` (3), `RepositoriesTest` (10), `MigrationTest` (8), `MonkModeRepositoryTest` (5), `LifeRuleRepositoryTest` (4), `PrayerJournalRepositoryTest` (3), `WeeklyEntryRepositoryTest` (2), `WeeklyReviewRepositoryTest` (3) | Robolectric, Room en memoria, `MigrationTestHelper` |
| `:feature:today` | `TodayViewModelTest` (7) | `:core:testing`, Turbine |
| `:feature:reading` | `ReadingViewModelTest` (10) | `:core:testing`, `StandardTestDispatcher` (temporizador) |
| `:feature:memorization` | `MemorizationTest` (10) | `:core:testing` |
| `:feature:prayer` | `PrayerViewModelTest` (3), `PrayerJournalViewModelTest` (3) | `:core:testing`, Turbine |
| `:feature:monkmode` | `MonkModeViewModelsTest` (6) | `:core:testing` |
| `:feature:armor` | `ArmorViewModelTest` (2) | `:core:testing`, Turbine |
| `:feature:liferules` | `LifeRulesTest` (3) | `:core:testing`, Turbine |
| `:feature:progress` | `WeekViewModelTest` (5) | `:core:testing`, Turbine |
| `:feature:settings` | `SettingsTest` (9) | `:core:testing` |
| `:tests:architecture` | `ModuleDependencyRulesTest` (10) | JUnit sobre archivos del repositorio |

Total: 235. Comando: `./gradlew test`. No hay todavía pruebas de UI (Compose), instrumentadas ni automáticas de `:platform:blocker`; la UI se verifica a mano en el emulador `panoplia` con `tools/emulator-shot.sh` (D-032).

## 11. Receta: añadir una feature nueva

1. Crear `feature/<nombre>/build.gradle.kts` con `alias(libs.plugins.panoplia.android.feature)` y `namespace = "com.panoplia.feature.<nombre>"`.
2. Declararla en `settings.gradle.kts` (bloque Android).
3. Si necesita datos nuevos: modelo e interfaz de repositorio en `:core:model`; entidad, DAO, migración (con prueba) e implementación en `:core:database`; añadir la tabla al respaldo (`BackupFormat.kt` y `RoomBackupRepository`); `@Binds` en `RepositoryModule`; doble en `:core:testing`.
4. Si genera progreso: emitir `ProgressEvent` por `ProgressEventSink`; no tocar el XP.
5. Si forma parte del circuito diario: implementar `CircuitStep` y registrarlo con `@IntoSet` en `MonkModeModule`; en `PanopliaApp`, darle nombre y destino.
6. Exponer rutas y `NavGraphBuilder.xxxScreen(callbacks)`; conectarla en `PanopliaApp` y añadir `implementation(projects.feature.<nombre>)` en `:app`.
7. Pruebas de ViewModel con `:core:testing`. Ejecutar `./gradlew test` (incluye la prueba de arquitectura).
8. Actualizar este documento y `HANDOFF.md`.
