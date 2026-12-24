# HANDOFF: memoria del proyecto Panoplia

> Registro de trabajo para retomar el proyecto en cualquier sesión. **Léelo antes de empezar** y **actualízalo al terminar** cada bloque de trabajo: estado actual, qué se hizo, qué falta y qué tener en cuenta. Las entradas del registro van de la más reciente a la más antigua.
>
> Documentos relacionados: [PANOPLIA_SPEC.md](PANOPLIA_SPEC.md) (qué construir), [ARCHITECTURE.md](ARCHITECTURE.md) (cómo está construido), [docs/decisions.md](docs/decisions.md) (decisiones D-xxx), [README.md](README.md) (comandos).

## Estado actual

| | |
| --- | --- |
| **Fase** | **Nuevo UI (RPG oscuro y dorado, D-065 a D-068): completo** (bloques 1 a 4: sistema de diseño en `:core:ui`; Hoy, Leer, Memorizar, Armadura y Ajustes según los mock-ups; el resto de pantallas con los mismos componentes). **Fase 3 (pulido), primera parte hecha:** revisión semanal completa y recordatorio de la noche (D-062 a D-064). Por decisión del usuario, el calendario de constancia, las estadísticas, la pantalla Progreso y el tema visual quedan para decidir con el uso. **Fase 2.5 (Modo Monje web): desarrollo completo** (sitios bloqueados, sesiones de enfoque, intentos registrados, día sin distracciones → Coraza). **Fase 2 (armadura): desarrollo completo** (bloques 1 a 4: XP, niveles, rango, Armadura; reglas de vida y cierre del día; bonus de misiones y XP del Modo Monje; diario de oración; servicio y reflexión semanal). Pendiente: su criterio de salida (las reglas de XP se sienten justas tras 2 semanas). Fases 1 y 1.5: pendiente probarlas en el teléfono real y el criterio de salida (2 semanas de uso diario). |
| **Build** | `./gradlew assembleDebug test` verde, sin warnings del compilador. |
| **Pruebas** | 235 pasando (dominio 114, común 1, datos 38, features 58, notificaciones 14, arquitectura 10). |
| **Base de datos** | Room v9 (migraciones automáticas v1→…→v9, probadas; v9 añade `planned_verses` y el recordatorio de la noche, D-064; v8 añade sitios, sesiones de enfoque e intentos, D-061). El XP se calcula desde `progress_events` (D-043); v5 añade las reglas de vida (D-049, D-050), v6 el diario de oración (D-052) y v7 las semanas (D-054). |
| **APK** | `dist/panoplia-0.11.0.apk` (copia de `app/build/outputs/apk/debug/app-debug.apk`, versión 0.11.0). Verificado en el emulador `panoplia` (Android 16, API 36). No probado en un teléfono real. |
| **Git** | Rama `master`. La Fase 1.5 está en `3c15ee4` ("trabajos en fase 2"). El bloque 1 de la Fase 2 está en `09df0fe` ("pending things"). Los bloques 2, 3 y 4, el ajuste del historial y la Fase 2.5 tienen commit (hasta `0cbf626`). La primera parte de la Fase 3 está **sin commit** (incluye `schemas/.../9.json`). |
| **Pantallas funcionales** | Primera vez (con reglas de vida), Hoy (con rango, XP del día y cierre del día), Reglas de vida, Cierre del día, Leer, Memorizar (biblioteca, editor, aprendizaje, repaso), Armadura, Ajustes (plan, meta, recordatorio diario y de la noche, versión, respaldo), Orar, Diario de oración (peticiones, gratitud, historial), Revisión semanal (resumen con retención y piezas, servicio, reflexión, intentos, plan de la próxima semana), Modo Monje (circuito, app o sitio en pausa, ajustes con sesión de enfoque y sitios web). |

## Entorno de desarrollo

- **SO:** Windows 11. **JDK:** 24 (el bytecode se compila a JVM 17).
- **Android SDK:** `C:\Users\David\Android\Sdk` con `platform-tools`, `platforms;android-36`, `build-tools;36.0.0` y `cmdline-tools/latest`. Licencias aceptadas. Emulador instalado con la imagen AOSP `android-36/default/x86_64` (sin Google Play) y el AVD `panoplia` (D-032).
- **`local.properties`:** `sdk.dir` apunta a esa ruta. Está en `.gitignore`.
- **Gradle:** wrapper 8.14.3 (`gradlew` / `gradlew.bat`).
- **Emulador:** arrancar con `C:\Users\David\Android\Sdk\emulator\emulator.exe -avd panoplia` (tarda unos 40 s). Instalar con `adb install -r app\build\outputs\apk\debug\app-debug.apk`. Navegar con `tools/emulator-shot.sh <nombre>` (captura y lista de textos con coordenadas) + `adb shell input tap X Y` / `input text 'palabra%sotra'` (sin tildes). Para probar repasos: `adb root`, `adb shell settings put global auto_time 0`, `adb shell date MMDDhhmmYYYY.ss` y reabrir la app; al terminar, devolver la hora y `auto_time 1`. `adb shell pm clear com.panoplia.app` reinicia la app como recién instalada.
- **Git Bash y adb:** usar `MSYS_NO_PATHCONV=1`; si no, rutas como `/sdcard/...` se convierten en rutas de Windows.
- **Instalar `sdkmanager` desde Git Bash no funciona** con paquetes que llevan `;` (cmd los separa). Usar `--package_file=<archivo>` o PowerShell con un archivo de paquetes.
- **Bloqueo de archivos en Windows (frecuente):** si un build falla con `The process cannot access the file because it is being used by another process`, ejecutar `./gradlew --stop` y repetir. No es un error del código. Ocurrió varias veces al compilar muchos módulos.

- **Archivo bloqueado por el editor:** el servidor de Gradle de VS Code puede tener abierto `core/database/build/.../classes.jar` y hacer fallar el build de la terminal. Cerrar VS Code (o detener su Gradle) y repetir.
- **Probar el Modo Monje en el emulador:** `adb shell settings put secure enabled_accessibility_services com.panoplia.app/com.panoplia.platform.blocker.BlockerAccessibilityService` y `adb shell settings put secure accessibility_enabled 1`; luego cambiar la hora como en los repasos.

## Próximos pasos

Para cerrar la Fase 1:

1. [x] ~~Commit del cierre de la Fase 1~~ (`7cdb057`). [x] ~~Commit de la Fase 1.5~~ (`3c15ee4`, incluye `4.json`). [x] ~~Commit del bloque 1 de la Fase 2~~ (`09df0fe`). [x] ~~Commit de los bloques 2, 3 y 4, el ajuste del historial y la Fase 2.5~~ (`0cbf626`). [ ] Commit de la primera parte de la Fase 3.
2. [x] ~~Probar en emulador~~ (hecho: primera vez, editor, 5 pasos de aprendizaje, Hoy, lectura con temporizador, repaso al día siguiente, exportar e importar respaldo).
   [ ] Probar en el teléfono real (`adb install -r app\build\outputs\apk\debug\app-debug.apk`), sobre todo el selector de archivos del respaldo, el teclado y que el recordatorio llegue con el ahorro de batería del fabricante.
3. [x] ~~Recordatorio diario~~ (hecho, D-033 y D-034).
4. [ ] **Criterio de salida:** usar la app a diario 2 semanas y anotar aquí los ajustes que pida el uso real.

Después (según el roadmap del spec):

5. [x] ~~**Fase 1.5, Modo Monje base**~~ (hecho en el emulador, D-036 a D-042).
   [ ] Probarlo en el teléfono real: activar el permiso de accesibilidad (con «Permitir ajustes restringidos»), una llamada y la alarma durante el bloqueo, y que el ahorro de batería del fabricante no detenga el servicio.
6. **Fase 2, armadura** (por bloques; criterio de salida: las reglas de XP se sienten justas tras 2 semanas):
   - [x] ~~**Bloque 1:** XP calculado desde `progress_events` con `XpRules`, niveles (`100 × n`), siete piezas, rango E-S, pantalla Armadura (quinta pestaña) y tarjeta de rango en Hoy~~ (D-043 a D-046).
   - [x] ~~**Bloque 2:** reglas de vida (Room v5, respaldo, Ajustes, primera vez), cierre del día con check-in → Coraza, bonus de las tres misiones y XP del Modo Monje a tiempo~~ (D-047 a D-050). Queda para la Fase 2.5: "día sin abrir apps bloqueadas → Coraza" (necesita `BlockAttempt`).
   - [x] ~~**Bloque 3, oración completa:** diario con peticiones (respondida → Escudo), gratitud (→ Escudo) e historial de sesiones~~ (D-051 a D-053).
   - [x] ~~**Bloque 4:** acción de servicio semanal (Calzado) y reflexión semanal (Yelmo) en la pantalla «Esta semana» de `:feature:progress`~~ (D-054 a D-056).
   - [ ] Ajustar el balance de `XpRules` con el uso real (anotar aquí qué se siente injusto).
7. [x] ~~**Fase 2.5, Modo Monje web:** bloqueo de sitios, sesiones de enfoque, registro de intentos y "día sin abrir apps bloqueadas → Coraza"~~ (D-058 a D-061).
   [ ] Probar en el teléfono real con Chrome (y el navegador que se use): que se lea la barra de direcciones, el bloqueo al escribir una dirección y al volver al navegador, y que el aviso del permiso de accesibilidad (ahora puede leer la pantalla de los navegadores) se entienda.
8. **Fase 3, pulido:**
   - [x] ~~Revisión semanal completa (retención, pieza más fuerte y más débil, plan de la próxima semana con meta y versículos) y recordatorio de la noche (cierre del día y revisión del domingo)~~ (D-062 a D-064).
   - [ ] Probar el recordatorio de la noche en el teléfono real (ahorro de batería del fabricante).
   - [ ] **A decidir por el usuario con el uso:** calendario de constancia, estadísticas, pantalla Progreso (dónde va: la barra ya tiene 5 pestañas). ~~Icono y splash propios~~ (hecho, D-069) y ~~tema visual de los mock-ups~~ (hecho, D-065 a D-068).

## Pendientes y deuda conocida

- **Verificación visual solo en emulador.** El nuevo tema oscuro y dorado no se ha visto en pantalla real. No se probó con textos muy largos ni con el teclado abierto sobre campos bajos.
- La pantalla de arranque del sistema muestra el icono genérico de Android unos segundos (no hay icono ni splash propios).
- **Sin pruebas de UI** (Compose) ni instrumentadas.
- Si el teléfono está apagado a la hora del recordatorio, ese día no hay aviso.
- El selector de hora de Material muestra AM/PM y textos de accesibilidad en el idioma del teléfono, no en el de la app.
- `combine` en los casos de uso puede emitir un estado intermedio (un fotograma) cuando dos flujos del mismo origen cambian a la vez.
- `VerseSource` no se usa todavía: el editor guarda directamente lo que el usuario pega.
- El calendario de constancia y las estadísticas no existen (pendientes de decisión del usuario).
- **Revisión semanal:** se puede planificar la próxima semana cualquier día, no solo el domingo; la tarjeta de Hoy solo aparece los domingos. La revisión no da XP (D-062). Elegir versículos no impide aprender otros (D-064).
- El Modo Monje no tiene pruebas automáticas del servicio de accesibilidad; se verificó a mano en el emulador.
- Ir al circuito desde la barra «Bloqueo matutino activo» cierra Leer u Orar y descarta un temporizador en marcha, igual que «atrás».
- **Armadura:** el XP se recalcula de todo el registro en cada cambio (unos 25 ms en el PC con 5 años de eventos; ya corre fuera del hilo de la interfaz, D-057). El historial muestra solo las últimas 5 actividades. El Calzado solo gana XP dominando versículos de paz hasta el bloque 4.
- **Modo Monje web:** solo se probó con el WebView Shell del emulador (no hay Chrome). Leer la barra depende del diseño de cada navegador (D-058). Las sesiones de enfoque no se pueden cancelar, ni siquiera con la salida de emergencia (esa es solo del bloqueo matutino). El día sin distracciones solo evalúa ayer (D-060).
- **Diario de oración:** marcar «respondida» no se deshace (D-052); borrar una entrada de gratitud no quita su XP (D-053); las peticiones no se pueden editar.
- **Reglas de vida:** no se pueden reordenar. El bonus de misiones solo se registra con la app abierta (D-047). Los eventos con fecha futura (de las pruebas con la hora cambiada en el emulador) aparecen en el historial.
- El icono de la pestaña Armadura es una persona (no hay escudo en `material-icons-core`, D-046). Falta la figura con las siete piezas del mock-up (`ref_assets/ui_mock-up.jpeg`).
- Migración a AGP 9 / Gradle 9 pendiente (D-001).
- Sin icono propio de la app. La ventana ya usa `Theme.Panoplia` (fondo oscuro desde el arranque).

## Registro de trabajo

### 2026-12-24: versión 0.11.0, APK y README

- **Versión:** `versionCode 11`, `versionName "0.11.0"` (nuevo diseño visual e ícono).
- **APK listo para el teléfono:** `dist/panoplia-0.11.0.apk` (debug, firmado con la clave de depuración: se instala encima de 0.10.0 sin perder datos). `dist/` está en `.gitignore`. Permisos verificados con `aapt`: notificaciones, arranque, alarma exacta; sin internet.
- **README reescrito como ficha técnica:** ficha rápida, propósito y principios, funcionalidades por área, sistema de progresión (rango y cómo sube cada pieza), stack con versiones, módulos, diseño, privacidad, calidad, estado por fase, instalación en el teléfono (batería, ajustes restringidos, respaldo semanal) y comandos.
- 235 pruebas en verde, sin warnings.

### 2026-12-24: nuevo UI, bloque 4 (pantallas sin mock-up)

- **Pedido del usuario:** llevar el bloque 4 manteniendo la misma idea de diseño en las pantallas sin mock-up.
- **`:core:ui`:** `ChoiceChip` (chip de selección: borde fino sin elegir; borde, texto y marca dorados al elegir, visible también dentro de una tarjeta destacada); `PanopliaTextField` admite `enabled`, `maxLines` y `keyboardActions`; el `PrimaryButton` desactivado pasa a dorado apagado en lugar de gris.
- **Reglas aplicadas en todas las pantallas:** botones `PrimaryButton` / `SecondaryButton`, campos `PanopliaTextField` (los que eran de varias líneas siguen siéndolo), barras `XpProgressBar`, chips `ChoiceChip`, márgenes `PanopliaSpacing`, textos secundarios en 12 sp, acciones destructivas o secundarias en texto neutro.
- **Memorizar:** editor, aprendizaje (barra de pasos dorada, referencia en dorado) y repaso («Bien» dorado relleno, «Otra vez» neutro, «Difícil» / «Fácil» con borde dorado).
- **Orar:** subtítulo «Efesios 6:18 · Orando en todo tiempo», tarjeta de oración hecha con indicador, diario con ícono; diario con pestañas sobre el fondo, gratitud en tarjetas y fecha de respuesta en dorado.
- **Revisión semanal:** resumen con dos cifras destacadas (versículos y retención) y las piezas más fuerte y más débil con su ícono; «Próxima semana» con `Stepper`; confirmaciones en dorado.
- **Reglas de vida y cierre:** número de cada regla en un círculo dorado; el check-in usa el mismo indicador circular que las misiones y la fecha dorada; XP del día con el ícono de la Coraza.
- **Modo Monje:** subtítulo, minutos mínimos con `Stepper`, circuito con el paso que toca en dorado, pantalla de app bloqueada con candado dorado.
- **Primera vez:** retrato del caballero con el anillo lleno en la bienvenida y barra de avance de los pasos.
- **Verificado en el emulador:** Orar, diario, cierre del día, revisión semanal, reglas de vida, Modo Monje, editor y aprendizaje; sin cierres. 235 pruebas en verde, sin warnings.
- **Primera vez (revisada después, con los datos del emulador respaldados y restaurados):** la bienvenida pasa a estar centrada (retrato de 160 dp, nombre, versículo dorado y texto en un mismo eje); en el último paso, «Añadir mi primer versículo» y «Atrás» van apilados a todo el ancho porque el texto no cabía en media pantalla.
- **Ícono de la app (D-069):** el usuario dejó `ref_assets/icon-1.jpeg` (escudo y espada dorados). Ícono adaptativo en `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` (y `_round`): fondo `@color/panoplia_background`, primer plano con la imagen en `mipmap-*/ic_launcher_foreground.png` (108–432 px) y capa monocroma `ic_launcher_monochrome.png` para los íconos con tema. Verificado en el cajón de apps y en la pantalla de arranque (Android 12+ usa el ícono). Para regenerarlo desde otra imagen cuadrada: el script de PowerShell está descrito en D-069.

### 2026-12-24: nuevo UI, bloque 3 (Armadura y Ajustes)

- **`:core:ui`:** `RankMedallion` (moneda dorada con la letra del rango), `Stepper` (botones redondos − / + con descripción para lector de pantalla), `PanopliaIcons.Remove`; `PanopliaTextField` admite etiqueta nula.
- **Armadura:** tarjeta de rango destacada con medalla, nivel promedio, XP total y de hoy, siguiente rango y barra dorada de avance (`rankProgress`); tarjetas de pieza con ícono propio (`ArmorPieceIcons`), «Nv.» dorado, `XpProgressBar` y XP para el siguiente nivel; historial en una tarjeta con divisores y «+N XP» dorado.
- **Ajustes:** descripciones en 12 sp; meta semanal con `Stepper` (también en la primera vez); campos con `PanopliaTextField`; «Editar reglas» y «Configurar» como botones secundarios dorados; «Exportar» dorado con ícono e «Importar» secundario; selector de libro como botón secundario neutro.
- **Verificado en el emulador:** Armadura (medalla, barra de rango, siete piezas con íconos y barras, historial con divisores) y Ajustes (radios dorados, `Stepper` redondo, interruptores, «Editar reglas» / «Configurar», «Exportar» / «Importar») siguen el mock-up 02; sin cierres. 235 pruebas en verde, sin warnings. El historial muestra un evento del 2 de enero de 2027: es un dato de prueba de cuando se adelantó el reloj del emulador, no un error.

### 2026-12-24: nuevo UI, bloque 2 (Hoy, Leer y Memorizar)

- **Pedido del usuario:** seguir con el bloque 2. El usuario dejó el retrato `ref_assets/profile-1.jpg` (caballero con corona de espinas), que ahora es el avatar.
- **`:core:ui`:** `RingedAvatar` (retrato en anillo de avance dorado con brillo suave; imagen `core_ui_avatar_knight.jpg`), `ArmorPieceIcons` (siete íconos de trazo dibujados a mano: cinturón, coraza, calzado, escudo, yelmo, espada y vela para la oración), `PanopliaTextField` (fondo de tarjeta, borde dorado al enfocar), `IconBadge` (ícono en recuadro), `CompactPrimaryButton` («+ Añadir»).
- **Dominio:** `ArmorStatus.rankProgress` (avance al siguiente rango contando el XP dentro de cada nivel; S = lleno). 2 pruebas.
- **Hoy:** fecha dorada bajo el título; retrato con el anillo de rango, etiqueta «Rango E · Nv. 1,0» y XP de hoy; cuadrícula «STATS» con el nivel de las siete piezas; misión que toca en dorado (la misma que abre «Empezar sesión»); botón dorado justo después de las misiones; cierre del día y semana debajo. Todo el bloque superior abre Armadura. `TodaySummary` gana `pieceLevels` y `rankProgress`.
- **Leer:** subtítulo «Lectura y Quest», tarjeta del plan con ícono de libro, campos `PanopliaTextField`, botón dorado con marca; tarjeta de lectura hecha con indicador.
- **Memorizar:** «+ Añadir» compacto en la cabecera; tarjeta de repasos con ícono de premio y botón dorado (o marca neutra si está al día); meta semanal con `XpProgressBar`; versículos en `InfoCard` con etiquetas (categoría, etapa, próximo repaso, elegido para la semana) y botón secundario para aprender. Los elegidos para la semana se destacan en dorado.
- **Verificado en el emulador:** las tres pantallas siguen los mock-ups; sin cierres. 235 pruebas en verde, sin warnings.
- **Ajuste pedido por el usuario:** el bloque del retrato y STATS se salía un poco del margen. Ahora son dos mitades iguales, cada una centrada (retrato a la izquierda, STATS en dos columnas a la derecha), y el brillo del retrato ya no pasa del tamaño del componente.

### 2026-12-24: nuevo UI, bloque 1 (sistema de diseño)

- **Pedido del usuario:** rediseñar el UI con los mock-ups y la especificación de `ref_assets/` (RPG oscuro y dorado).
- **`:core:ui`:** `PanopliaPalette` (tokens), esquema de color oscuro y dorado como estilo por defecto (`SOLO_LEVELING`), `PanopliaTypography`, `PanopliaShapes`, `PanopliaSpacing`, `PanopliaIcons` (con `material-icons-extended`). Componentes rehechos: `InfoCard` (borde fino, variante destacada dorada, clic opcional), `MissionCard` (estado activo, tachado al terminar), `StatPill`, `ScreenHeader` (subtítulo dorado opcional y acciones), `TimerCard` (centrado). Nuevos: `PrimaryButton`, `SecondaryButton`, `XpProgressBar`, `TagChip`, `SectionHeader`.
- **`:app`:** barra inferior con borde superior, activo en dorado sin píldora, íconos de trazo / relleno (casa, libro, estrella, escudo, engrane); banner de bloqueo dorado; `Theme.Panoplia` y barras del sistema oscuras.
- **Verificado en el emulador:** arranque sin destello claro; Hoy, Leer, Memorizar, Armadura y Ajustes ya en el estilo oscuro y dorado. Pendiente por pantalla: cabeceras y detalles de los mock-ups (rango con emblema en Hoy, tarjetas de Leer con ícono, «Añadir» y chips en Memorizar, tarjetas de piezas en Armadura, botones del sistema en Ajustes). 233 pruebas en verde, sin warnings.

### 2026-12-24: Fase 3, revisión semanal y recordatorio de la noche

- **Pedido del usuario:** de la Fase 3, solo la revisión semanal y los recordatorios. El resto (calendario, estadísticas, pantalla Progreso, icono, tema visual) lo decidirá con el uso.
- **Dominio:** `ArmorStatus.weekXp` con `strongestThisWeek` / `weakestThisWeek`; `Retention` en `:domain:srs`. 4 pruebas.
- **Datos:** Room v9 con `planned_verses` y `settings.evening_reminder_*`; `ReviewLogRepository.observeBetween`; `WeeklyGoalRepository.observePlannedVerses` / `planWeek`; respaldo ampliado y validado; fakes actualizados. 4 pruebas (incluida la migración 8 → 9).
- **Revisión semanal** (`:feature:progress`): la pantalla pasa a «Revisión semanal» con tarjeta de resumen (versículos, retención, pieza más fuerte y más débil con sugerencia) y tarjeta «Próxima semana» (meta con − / +, elegir hasta esa cantidad de versículos nuevos o en aprendizaje, guardar). 2 pruebas.
- **Biblioteca:** los versículos elegidos para la semana van primero con «Elegido para esta semana». 1 prueba. **Hoy:** tarjeta «Revisión del domingo» solo los domingos. 2 pruebas.
- **Recordatorio de la noche** (`:platform:notifications`): `EveningReminder` con alarma propia, canal propio y texto según lo pendiente; tarjeta en Ajustes (apagado por defecto, 21:00); `ReminderRescheduleReceiver` reprograma ambos. 6 pruebas.
- **Verificado en el emulador:** actualización 0.9.0 → 0.10.0 con datos; resumen (retención 100 %, Cinturón +50 como más fuerte, Espada +15 como más débil); plan del 28 de diciembre con meta 2 y Josué 1:9; recordatorio activado con dos alarmas independientes (6:00 y 21:00); a las 21:00 del jueves llegó «Haz el check-in…»; el domingo 3 de enero (sin plan para la semana siguiente) llegó el texto con check-in y revisión, Hoy mostró «Revisión del domingo» y la meta 0/2, y la biblioteca marcó Josué 1:9 como elegido. Reloj del emulador restaurado. Sin cierres. 233 pruebas en verde, sin warnings.

### 2026-12-22: Fase 2.5, Modo Monje web

- **Modelo y dominio:** `SiteRule`, `FocusSession`, `BlockAttempt`, `BlockTargetKind`; `MonkModeRepository` ampliado; `SiteMatcher`; `BlockPolicy` con `BlockReason.Focus` y `reasonToBlockSite`; `ObserveFocusSession` (duraciones 25/50/90/120); `RecordBlockFreeDays`; `ProgressEvent.BlockFreeDay` (15 XP a la Coraza). 9 pruebas nuevas.
- **Datos:** Room v8 (`site_rules`, `focus_sessions`, `block_attempts`), respaldo ampliado, fakes actualizados. 2 pruebas (incluida la migración 7 → 8).
- **Servicio:** lee la barra de direcciones de los navegadores conocidos (`BrowserAddressBar`, D-058), aplica las sesiones de enfoque y registra los intentos (uno por objetivo y minuto). Texto del permiso actualizado.
- **Pantallas:** en Ajustes del Modo Monje, tarjeta «Sesión de enfoque» (duración, confirmación, estado) y «Sitios web bloqueados por horario» (añadir con validación, editar, borrar, interruptor). En «Esta semana», tarjeta de intentos. 2 pruebas.
- **Verificado en el emulador** (con el WebView Shell): actualización 0.8.0 → 0.9.0 con datos; dominio inválido rechazado y «www.example.com/hola» guardado como «example.com»; fuera de horario el sitio abre; con una sesión de enfoque de 25 min se bloquean `m.example.com`, Calendar (en la lista con su horario inactivo) y una dirección escrita a mano en la barra; «Esta semana» muestra 2 intentos (Calendar y example.com); la Coraza sube 15 XP por el 21 de diciembre sin intentos. Actualizar la app mantiene activo el servicio. Sin cierres. 214 pruebas en verde, sin warnings.
- **Nota:** en la primera prueba al escribir la dirección no hubo bloqueo; con un registro temporal se vio que el flujo funciona (bloqueó en cuanto la barra perdió el foco) y no se pudo reproducir el fallo. Vigilarlo en el teléfono real.
- **El emulador queda con una sesión de enfoque hasta las 20:41 del 22 de diciembre** (Calendar y example.com en pausa hasta entonces).

### 2026-12-22: historial de XP reducido (D-057)

- **Pedido del usuario:** que el historial de la Armadura muestre solo las últimas 5 actividades con XP, para que no crezca ni cause lentitud.
- `ArmorStatus.history` lleva solo 5 premios (`HISTORY_SIZE`); el título pasa a «Últimas actividades con XP». El XP total y los niveles siguen saliendo de todo el registro.
- **Medido:** el coste real no era la lista sino recalcular todos los eventos: unos 25 ms en el PC con 20 136 eventos. `ObserveArmorStatus` corre ahora en `dispatchers.default` (antes en el hilo de la interfaz). `TestDispatcherProvider` nuevo en `:core:testing`.
- **Verificado en el emulador:** la Armadura muestra 5 actividades. 202 pruebas en verde, sin warnings.

### 2026-12-22: Fase 2, bloque 4 (servicio y reflexión semanal)

- **Dominio:** `ProgressEvent.ServiceActionDone` y `WeeklyReflectionWritten`; 40 XP al Calzado y 40 al Yelmo, una vez por semana (D-055). 2 pruebas.
- **Datos:** Room v7 con `weekly_entries` (D-054); `WeeklyEntryRepository` / `RoomWeeklyEntryRepository`; respaldo ampliado; `FakeWeeklyEntryRepository`. 3 pruebas (incluida la migración 6 → 7).
- **`:feature:progress`** (deja de estar vacío): pantalla «Esta semana» con la meta de versículos, la acción de servicio (tipo y nota) y la reflexión con una pregunta que rota cada semana (D-056). 2 pruebas.
- **Hoy:** sección «Esta semana» con el estado de servicio y reflexión. Textos de la Armadura actualizados.
- **Verificado en el emulador:** actualización 0.7.0 → 0.8.0 con datos; servicio «Compartir un versículo» con nota; reflexión guardada; Hoy muestra ambos hechos y +195 XP (antes 115). Sin cierres. 202 pruebas en verde, sin warnings.
- **Con esto, la Fase 2 tiene el desarrollo completo.** Falta su criterio de salida: usarla 2 semanas y ajustar `XpRules` si algo se siente injusto.

### 2026-12-22: Fase 2, bloque 3 (oración completa)

- **Dominio:** `ProgressEvent.PrayerAnswered` y `GratitudeLogged`; `XpRules` con 20 XP por petición respondida (una vez por petición) y 5 por gratitud (hasta 3 al día), al Escudo. 2 pruebas.
- **Datos:** Room v6 con `prayer_requests`, `gratitude_entries` y `progress_events.request_id`; `PrayerJournalRepository` / `RoomPrayerJournalRepository`; `PrayerRepository.observeRecentLogs`; respaldo ampliado; `FakePrayerJournalRepository`. 4 pruebas (incluida la migración 5 → 6).
- **`:feature:prayer`:** pantalla `prayer/journal` con pestañas Peticiones (añadir, quitar, marcar respondida con nota y confirmación), Gratitud (añadir, borrar) e Historial (últimas 50 sesiones). Tarjeta en Orar con las peticiones pendientes. «Nota o petición» pasa a «Nota». 3 pruebas.
- **Verificado en el emulador:** actualización 0.6.0 → 0.7.0 con datos; dos peticiones; marcar una respondida con nota (pasa a Respondidas); cuatro entradas de gratitud (el Escudo suma 15, por el tope de 3); historial de sesiones; Escudo con 35 XP y Hoy con +115 XP. Sin cierres. 195 pruebas en verde, sin warnings.
- **Observado:** cerrar el teclado con la tecla Escape de adb cierra también el diálogo de «respondida». No pasa con el botón atrás normal del teléfono, así que no lo cambié. Desde Armadura, la pestaña «Hoy» reabre el diario si quedó abierto (pila de la pestaña, D-045); un segundo toque vuelve a Hoy.

### 2026-12-22: Fase 2, bloque 2 (reglas de vida y cierre del día)

- **Dominio:** `ProgressEvent.LifeRulesCheckedIn` y `DailyMissionsCompleted`; `XpRules` con reglas de vida, bonus de misiones y Modo Monje; `RecordDailyMissions` (D-047, D-048). 6 pruebas nuevas.
- **Datos:** Room v5 con `life_rules`, `rule_checks` y tres columnas nuevas en `progress_events` (D-049, D-050); `LifeRuleRepository` / `RoomLifeRuleRepository`; respaldo ampliado y validado; `FakeLifeRuleRepository`. 5 pruebas nuevas (incluida la migración 4 → 5).
- **`:feature:liferules`** (módulo nuevo): editar reglas (añadir, editar, quitar, máximo 5) y cierre del día (marcar, guardar, corregir, XP del día). 3 pruebas.
- **Conexiones:** tarjeta en Ajustes, cuarto paso en la primera vez, sección «Cierre del día» en Hoy (solo si hay reglas), vigilante en `PanopliaApplication`. Textos de la Armadura actualizados.
- **Verificado en el emulador:** actualización 0.5.0 → 0.6.0 con datos; las tres misiones hechas generan el bonus (+30 XP, 70 en el día); crear dos reglas desde Ajustes; la tarjeta del cierre en Hoy; check-in 2/2 → +20 XP; corregirlo a 1/2 → el XP baja a 80; historial con «Tres misiones del día» y «Reglas de vida». Sin cierres. 186 pruebas en verde, sin warnings.
- **No verificado en pantalla:** el paso nuevo de la primera vez (habría que borrar los datos del emulador; está cubierto por la prueba del ViewModel) y el XP del Modo Monje a tiempo (habría que cambiar la hora; cubierto por pruebas). Editar una regla solo se probó en pruebas.

### 2026-12-22: revisión de la Fase 1.5 y Fase 2, bloque 1 (XP y Armadura)

- **Revisión de lo pendiente de la Fase 1.5:** el commit ya estaba hecho (`3c15ee4`, con el esquema `4.json`). La importación de un respaldo con datos del Modo Monje ya tiene prueba automática (`respaldo_incluyeModoMonjeYOracion`). Lo que queda es manual en el teléfono real: activar el permiso de accesibilidad a mano, una llamada y la linterna durante el bloqueo, y el ahorro de batería del fabricante.
- **Dominio (`:domain:progression`):** `XpRules`, `XpCalculator` (eventos → `XpAward`, D-043, D-044), `LevelCurve`, `LevelProgress`, `Rank`, `ArmorPieces`, `ObserveArmorStatus`. 12 pruebas escritas con el código.
- **Datos:** `ProgressEventRepository` en `:core:model`; `ProgressEventDao.observeAll()` y `RoomProgressEventRepository` (lee y descarta tipos desconocidos); `FakeProgressEventRepository` en `:core:testing`. Sin cambio de esquema.
- **`:feature:armor`:** rango, nivel promedio, XP total y de hoy, siete piezas con nivel y barra, cómo ganar XP en las piezas vacías e historial de los últimos 30 premios. Quinta pestaña.
- **Hoy:** tarjeta con rango, nivel promedio y XP del día que lleva a la Armadura.
- **Corregido:** desde Orar, la pestaña «Hoy» no hacía nada (D-045).
- **Verificado en el emulador:** actualización 0.4.0 → 0.5.0 con los datos de antes (79 XP recalculados del historial), registrar 10 minutos de oración suma +20 XP en Hoy al instante, historial, decimales con coma, tema oscuro, navegación entre pestañas (Leer conserva lo escrito). Sin cierres inesperados. 171 pruebas en verde, sin warnings.
- **Observado, sin investigar:** al arrancar el emulador en frío, la app mostró un momento el circuito del bloqueo a las 16:43 (el reloj del emulador aún no estaba sincronizado); al reabrirla, todo normal.

### 2026-12-21: Fase 1.5, Modo Monje base

- **Dominio y datos:** `:domain:monkmode` (estado y reglas de bloqueo), Room v4 (oración, configuración, horarios, salidas de emergencia) y respaldo ampliado.
- **Bloqueo:** servicio de accesibilidad en `:platform:blocker`; llamadas, alarma, inicio, teclado y Ajustes nunca se bloquean.
- **Pantallas:** circuito, salida de emergencia (60 s y frase), app en pausa, ajustes del Modo Monje, Orar. Hoy pasa a 3 misiones.
- **Leer:** mínimo con temporizador durante el bloqueo.
- **Corregido durante la verificación:** abrir una app bloqueada con un paso a medias borraba el temporizador (D-041); punto doble tras «a. m.».
- **Verificado en el emulador:** actualización 0.3.0 → 0.4.0; bloqueo a las 5:00 con otra app ya abierta; Cámara y Mensajes bloqueadas; teléfono, reloj, Ajustes e inicio abren; salida de emergencia; horario de Calendario (bloquea y se libera a su hora); circuito completo desbloquea; desbloqueo solo a las 9:00; sigue activo tras actualizar la app y tras reiniciar. Sin cierres inesperados. **No probado:** activar el permiso a mano (se activó por adb), una llamada real, la linterna y la importación de un respaldo con datos del Modo Monje desde la interfaz. 156 pruebas en verde.

### 2026-12-21: cierre del desarrollo de la Fase 1

- **Recordatorio diario** (D-033, D-034): módulo nuevo `:platform:notifications`; tarjeta en Ajustes con interruptor, hora, hábito y aviso si las notificaciones están bloqueadas; Room v3; campos opcionales en el respaldo (los respaldos anteriores se importan igual).
- **Cambio de día** (D-035): Hoy, Leer, Memorizar y Ajustes cambian de fecha con la app abierta.
- Los campos de texto de Ajustes (`SettingsTextField`) muestran el texto local mientras tienen el foco, para no perder letras al escribir rápido.
- **Build:** los assets de prueba dependen ahora de `copyRoomSchemas`; antes, la primera prueba tras subir la versión de Room no encontraba el esquema nuevo.
- **Verificado en el emulador:** actualización 0.2.0 → 0.3.0 conservando datos, permiso denegado y concedido, hábito y hora, medianoche con la app abierta, aviso a las 6:00 con la app cerrada, abrir desde el aviso, y alarma restaurada tras actualizar y tras reiniciar. Sin cierres inesperados. 132 pruebas en verde.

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
