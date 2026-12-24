# Decisiones de desarrollo

Decisiones no cubiertas por `PANOPLIA_SPEC.md`. Regla: la opción más simple que respete la modularidad (sección 0).

## Fase 0

**D-001. Versiones de herramientas.** Gradle 8.14.3, AGP 8.13.2, Kotlin 2.2.21, KSP 2.2.21-2.0.5, Hilt 2.57.2, Room 2.7.2, Compose BOM 2025.10.01, compileSdk/targetSdk 36, minSdk 26. Es la última combinación estable de la línea AGP 8 / Gradle 8. AGP 9 (Gradle 9, Kotlin integrado en AGP) queda como migración aparte, cuando el MVP esté estable. Todo vive en `gradle/libs.versions.toml`.

**D-002. Interfaces de repositorio en `:core:model`.** El patrón de la sección 2.4 pide que las features usen interfaces de repositorio y que la implementación viva en `:core:database`. Como una feature no puede depender de otra y la lista de la sección 2.1 no tiene `:core:data`, las interfaces van en `com.panoplia.core.model.repository`. Las extensiones de la sección 2.3 (`CircuitStep`, `BlockerController`, `VerseSource`) van en `com.panoplia.core.model.extension` y los eventos en `com.panoplia.core.model.event`.

**D-003. `java.time` en el dominio.** `:domain:*` y `:core:model` usan `java.time.LocalDate`: es JVM, no Android, así que cumple la regla 2.2.2. Si algún día se porta a iOS (sección 11), se sustituye por `kotlinx-datetime`.

**D-004. Módulos Android opcionales sin SDK.** `settings.gradle.kts` incluye los módulos Android solo si encuentra el Android SDK (`local.properties` con `sdk.dir`, `ANDROID_HOME` o `ANDROID_SDK_ROOT`). Así el dominio y la prueba de arquitectura se compilan y prueban en una máquina con solo un JDK. Con el SDK presente se incluye todo.

**D-005. Módulos Hilt de datos en `:app`.** La base de datos, los DAOs y los `@Binds` de repositorios se declaran en `app/.../di`. `:core:database` solo usa `@Inject` (javax.inject), sin Hilt. Cumple la regla 2.2.4: solo `:app` conoce las implementaciones concretas.

**D-006. Almacenamiento en Room.** Los enums se guardan por nombre (texto) y, al leer, un valor desconocido cae a un valor por defecto. Las fechas de calendario se guardan como `epochDay` (Long); los instantes, como milisegundos. Esquemas exportados en `core/database/schemas` (subirlos al repositorio). Nunca `fallbackToDestructiveMigration`: cada cambio de esquema sube la versión y agrega una migración (ver D-017).

**D-007. Prueba de arquitectura.** Módulo JVM `:tests:architecture` (añadido a la estructura de la sección 2.1). Lee los `build.gradle.kts` y las fuentes y falla si: una feature depende de otra feature o de algo que no sea `:core:*`/`:domain:*`; un módulo `:domain:*` usa plugins o imports de Android, Room, Compose, Hilt; `:core:model`/`:core:common` dependen de Android; `:core:*` depende de features/plataforma/app; alguien que no sea `:app` usa `:platform:*`; o un módulo no está declarado en `settings.gradle.kts`. Se ejecuta con `./gradlew test`.

**D-008. SM-2 simplificado, detalles.** Fórmulas en `Sm2Scheduler`: Otra vez → 1 día, facilidad −0,20, repeticiones a 0, +1 fallo. Difícil → intervalo × 1,2, facilidad −0,15. Bien → intervalo × facilidad. Fácil → facilidad +0,15 y intervalo × facilidad × 1,3. Siempre crece al menos un día (salvo Otra vez) y se garantiza Difícil < Bien < Fácil, cada uno al menos un día más que el anterior (ver D-030). Facilidad entre 1,3 y 3,5; intervalo máximo 365 días. Dominado con intervalo ≥ 60 días; un "Otra vez" sobre una tarjeta dominada la devuelve a Repaso. Todo está en `Sm2Config`.

**D-009. Racha congelada.** Una congelación por semana (lunes a domingo) cubre un día fallado aislado, rodeado de días con lectura. Dos días fallados seguidos rompen la racha. Si ayer se falló y hoy aún no hay lectura, ayer cuenta como congelado de forma provisional: leer hoy salva la racha (principio 3: sin castigos). Configurable en `StreakConfig`.

**D-010. Pantalla Hoy en la Fase 0.** Muestra lectura y repaso con datos reales (Room) y la oración deshabilitada ("Fase 2"). El contador es "x/2 misiones" hasta que exista la oración. El XP del día se añade en la Fase 2. La pantalla aún no navega a Leer ni Memorizar (Fase 1).

**D-011. Iconos.** Material3 1.4 ya no incluye `material-icons-core`; los indicadores de estado se dibujan con `Canvas` en `:core:ui`. Para la barra inferior, `:app` añade `material-icons-core` (gestionado por el BOM); no se usa `material-icons-extended` por su tamaño (D-025).

**D-012. Copia de seguridad.** `android:allowBackup="false"`: los datos no salen del dispositivo por la copia automática de Google. El respaldo será el JSON versionado de Ajustes (Fase 1).

**D-013. Firma.** El build `release` se firma con la clave de depuración mientras la instalación sea personal por APK.

## Fase 1

**D-014. Módulo `:domain:reading`.** El plan de lectura (libre, por libro, Biblia en un año) y la tabla de los 66 libros con sus capítulos son Kotlin puro y no encajan en `:domain:srs` ni en `:domain:progression`, así que tienen módulo propio. Los nombres de los libros son datos de referencia (no texto bíblico).

**D-015. Ejercicios de recuerdo en `:domain:srs`.** Cloze, primeras letras, comparación de texto, pasos de aprendizaje y elección del modo de repaso viven en `com.panoplia.domain.srs.recall`. Son lógica de memorización pura, probada sin Android.

**D-016. Casos de uso de dominio con repositorios.** Cuando dos features necesitan el mismo cálculo (por ejemplo, el estado de la meta semanal en Hoy y en Memorizar), el caso de uso vive en `:domain:*` y recibe las interfaces de repositorio de `:core:model` (Kotlin puro). Se permite `javax.inject.Inject` en `:domain:*` (es una anotación Java sin Android); Dagger y Hilt siguen prohibidos.

**D-017. Migraciones automáticas.** Si Room puede deducir el cambio (tablas nuevas, columnas anulables), se declara `AutoMigration` en `@Database`; si no, se escribe una `Migration` en `PanopliaMigrations`. Toda migración tiene prueba con `MigrationTestHelper` (Robolectric) contra los esquemas exportados. v1 → v2 es automática.

**D-018. Módulo `:core:testing`.** Repositorios falsos en memoria, `FixedTimeProvider` y `MainDispatcherRule`, compartidos por las pruebas de todas las features (`testImplementation`, añadido por el convention plugin de features). Los módulos `:domain:*` no lo usan: su regla de pureza solo permite `:core:model` y `:core:common`, así que sus pruebas tienen dobles propios.

**D-019. Navegación por feature.** Cada feature expone constantes de ruta y extensiones `NavGraphBuilder.xxxScreen(...)` o `xxxGraph(navController)`. La navegación interna de una feature (por ejemplo, biblioteca → editor → aprendizaje) se resuelve dentro de su grafo. Todo lo que cruza features llega como callback y lo decide `:app` en `PanopliaApp`. Rutas con texto (no rutas tipadas) por simplicidad.

**D-020. Respaldo JSON.** Formato `panoplia-backup` versión 1, independiente de las entidades (DTOs con kotlinx.serialization en `:core:database/backup`). Importar valida formato, versión y claves foráneas antes de tocar la base; después reemplaza todo en una transacción. La lectura y escritura del archivo (Storage Access Framework) ocurre en la capa de UI de Ajustes; el ViewModel solo maneja texto y es probable sin Android.

**D-021. Meta semanal.** `weekly_goals` guarda la meta de cada semana (lunes). Los versículos logrados no se guardan: se cuentan con `cards.learned_at`. Cambiar la meta en Ajustes fija la de esta semana y la meta por defecto de las siguientes. Una semana sin fila usa la meta por defecto.

**D-022. Avance del plan de lectura.** El plan avanza por días con lectura desde su inicio, no por calendario, y sin contar hoy: un día sin leer no hace saltar el plan y la sugerencia de hoy no cambia al registrar la lectura. Cambiar de tipo de plan o de libro lo reinicia desde hoy.

**D-023. Repaso.** El usuario puede escribir su respuesta (opcional) o decirla en voz alta; al mostrar la respuesta se compara si escribió algo. Se califica siempre a mano (Otra vez, Difícil, Bien, Fácil), con el intervalo resultante en cada botón. La cola es una instantánea al empezar: "Otra vez" programa para mañana y no vuelve a aparecer en la misma sesión. El sentido inverso (texto → referencia) sale una de cada tres veces cuando la tarjeta tiene dos repasos o más.

**D-024. Sesión de aprendizaje.** Abrir la sesión pasa la tarjeta de NEW a LEARNING (se puede salir y continuar). Ningún paso bloquea el avance: los cloze se comprueban y muestran la respuesta correcta; en "escribir de memoria" el umbral del 90 % solo informa. Al terminar se programa el primer repaso (mañana), se guarda `learned_at` y se emite `VerseLearned`. Repetir la sesión con un versículo que ya está en repaso es una práctica que no cambia su programación.

**D-025. Pantalla inicial.** `MainViewModel` lee una sola vez si el flujo de primera vez está completo y elige el destino inicial. Terminar la primera vez lleva a Hoy y abre el editor del primer versículo, que al guardar va directo a su sesión de aprendizaje.

**D-026. Eventos de progreso persistidos desde la Fase 1.** `RoomProgressEventSink` guarda cada `ProgressEvent` en `progress_events` (solo se agrega). Así, al llegar la Fase 2, el XP se podrá calcular también sobre la historia previa.

**D-027. Recordatorio pospuesto (resuelta en D-033).** El recordatorio diario (sección 6) necesita alarmas y notificaciones (permiso `POST_NOTIFICATIONS`, receptor de arranque). Se deja para un bloque propio dentro de la Fase 1, probablemente en un módulo `:platform:notifications`, en lugar de mezclarlo con Ajustes.

## Verificación en emulador (Fase 1)

**D-028. Prefijo de recursos por módulo.** Al fusionar recursos en `:app`, dos módulos con un string del mismo nombre se pisan sin aviso (pasó con `action_back`: "Atrás" salía como "Volver"). Regla: todo recurso genérico lleva el nombre del módulo como prefijo (`settings_action_back`, `memorization_action_back`). `ModuleDependencyRulesTest` falla si dos módulos definen el mismo recurso.

**D-029. Fechas en el idioma de la app.** Las fechas se formatean con `formatDate()` de `:core:ui`, que usa el idioma declarado en el recurso `core_ui_locale_tag` (`es`), no el del sistema. Así no se mezclan idiomas si el teléfono está en inglés. Una traducción futura define su propio `core_ui_locale_tag`.

**D-030. Intervalos estrictamente crecientes.** Con intervalos cortos, "Bien" y "Fácil" redondeaban al mismo número de días (2,5 → 3 y 3,45 → 3), así que "Fácil" no tenía efecto. Ahora Bien ≥ Difícil + 1 y Fácil ≥ Bien + 1 (tope común de 365 días). Tras el aprendizaje: Difícil 2, Bien 3, Fácil 4 días.

**D-031. Colores de contenedor en el tema.** Material 3 usa `surfaceContainer*` en la barra inferior, tarjetas y diálogos; sin definirlos, aparecían los lilas por defecto. Los tres esquemas (sobrio claro, sobrio oscuro, Solo Leveling) definen ahora `surfaceDim/Bright`, `surfaceContainerLowest…Highest` y `tertiary*`.

**D-032. Emulador de desarrollo.** AVD `panoplia` con la imagen AOSP `system-images;android-36;default;x86_64` (sin servicios de Google, que la app no necesita; permite `adb root` para cambiar la fecha y probar repasos). Aceleración WHPX. El AVD se creó escribiendo sus archivos en `C:\Users\David\.android\avd` porque `avdmanager.bat` falla con los `;` del nombre del paquete. `tools/emulator-shot.sh` captura pantalla y lista los textos visibles con coordenadas para navegar con `adb shell input tap`.

## Cierre de la Fase 1

**D-033. Recordatorio diario.** Vive en `:platform:notifications`. Ajustes solo guarda `ReminderConfig` (activo, hora, hábito al que se ata); `PanopliaApplication` observa los ajustes y programa la alarma, así que importar un respaldo también la actualiza. Hay una sola alarma, la siguiente: cada aviso programa el del día siguiente, y se reprograma al reiniciar, actualizar la app o cambiar la hora o la zona. No avisa si la lectura está hecha y no hay repasos pendientes.

**D-034. Alarma exacta.** Una alarma inexacta tenía un margen de una hora (medido con `dumpsys alarm`), demasiado para un aviso "a hora fija". Se usa `setExactAndAllowWhileIdle` con `USE_EXACT_ALARM` (Android 13+, se concede al instalar) y `SCHEDULE_EXACT_ALARM` hasta Android 12L. Google Play limita `USE_EXACT_ALARM` a alarmas y calendarios: revisarlo si algún día se publica. El bloqueo matutino de la Fase 1.5 necesitará lo mismo.

**D-035. Cambio de día.** `TimeProvider.observeToday()` consulta la fecha cada 5 segundos mientras alguien la observa, en lugar de esperar hasta la medianoche, porque `delay` no avanza con el teléfono dormido. En Leer, si ayer ya se registró la lectura, el formulario se limpia; si se estaba escribiendo al pasar la medianoche, se conserva y cuenta para el día en que se guarda.

## Fase 1.5: Modo Monje base

**D-036. Un servicio de accesibilidad, sin alarmas ni servicio en primer plano.** `BlockerAccessibilityService` detecta la app que pasa al frente y además la revisa cada minuto. El estado (`IDLE`, `LOCKED`, `UNLOCKED`) nunca se guarda: se calcula con la hora, la configuración, los pasos y la salida de emergencia, así que no hay nada que restaurar tras un reinicio; Android vuelve a iniciar el servicio. Usa `canRetrieveWindowContent="false"`: no puede leer la pantalla. En lugar de un overlay, trae Panoplia al frente, y no hace falta el permiso de mostrarse sobre otras apps.

**D-037. Válvulas de seguridad.** Llamadas, reloj, pantalla de inicio, teclados, interfaz del sistema (linterna) y Ajustes nunca se bloquean (`EssentialPackages`); no aparecen en la lista de apps elegibles. A la hora límite se desbloquea solo. La salida de emergencia pide esperar 60 segundos y escribir una frase, y queda registrada en `emergency_exits`. Como Ajustes siempre abre, el servicio también se puede desactivar desde ahí.

**D-038. Ajustes del Modo Monje de solo lectura durante el bloqueo.** Incluye los horarios. Para salir está la salida de emergencia.

**D-039. Oración mínima adelantada.** El circuito exige orar, así que `:feature:prayer` tiene ya temporizador, minutos y nota. Peticiones, categorías y lo demás siguen en la Fase 2.

**D-040. Mínimos con temporizador.** Con el bloqueo activo, Leer y Orar no aceptan minutos escritos a mano por debajo del mínimo cronometrado. Fuera del bloqueo, el temporizador es opcional. Un versículo sin repasos pendientes cuenta como paso hecho.

**D-041. No se abandona un paso a medias.** Si se intenta abrir una app bloqueada mientras se lee, ora o repasa, Panoplia vuelve a esa pantalla y no al circuito, que borraría el temporizador y lo escrito.

**D-042. `BlockerController` redefinido.** Solo dice si el servicio está activo y qué apps hay instaladas. Las reglas están en `:domain:monkmode` y el servicio las aplica. El bonus de XP y el registro de intentos de bloqueo quedan para las Fases 2 y 2.5.

## Fase 2: armadura (bloque 1, XP y pantalla Armadura)

**D-043. El XP se calcula, no se guarda.** El spec pedía una tabla `XpEvent` de solo agregar. En su lugar, `XpCalculator` (puro, en `:domain:progression`) convierte el registro `progress_events` en premios de XP cada vez que se observa, aplicando `XpRules`. Así cambiar una regla reajusta todo el historial sin migraciones, el respaldo no cambia y no hay dos registros que puedan desincronizarse. Los eventos de días anteriores a la Fase 2 ya cuentan. Si el cálculo llega a ser lento (miles de eventos), se puede cachear sin cambiar el contrato.

**D-044. Detalles de las reglas iniciales.** Lectura: 20 XP la primera de cada día (registrar dos lecturas el mismo día no duplica) y +5 si alguna lleva nota. Bonus de racha: +30 cada vez que los días seguidos con lectura llegan a un múltiplo de 7 (días seguidos simples, sin rachas congeladas, para que el cálculo dependa solo de los eventos). Repaso correcto: Difícil, Bien y Fácil (5 XP); Otra vez no da XP. Dominado: 100 a la Espada y 100 a la pieza de su categoría; si la pieza es la Espada o no hay, no se duplica. Oración: 2 XP por minuto, con un tope de 60 XP por día. Nivel promedio redondeado hacia abajo para el rango. El bonus de misiones diarias, el XP del Modo Monje (8.5) y las reglas de vida llegan en el bloque siguiente: necesitan saber si el día quedó completo, y eso no sale de los eventos actuales.

**D-045. Barra inferior desde pantallas que no son pestaña.** En Orar (abierta encima de Hoy), tocar «Hoy» no hacía nada: `popUpTo(start) { saveState = true }` + `restoreState` volvía a poner Orar encima. Ahora, si la pantalla actual no es una pestaña y el destino ya está en la pila, se vuelve a él con `popBackStack`. Entre pestañas se sigue guardando el estado (Leer conserva lo escrito y el temporizador). Si se cambia a otra pestaña desde Orar, al volver a «Hoy» reaparece Orar (cada pestaña recuerda su pila) y un segundo toque vuelve a Hoy.

**D-046. Armadura como quinta pestaña.** Entre Memorizar y Ajustes, con el icono `Person` (el paquete `material-icons-core` no trae un escudo; añadir `material-icons-extended` solo por un icono no compensa). Hoy muestra además una tarjeta con el rango, el nivel promedio y el XP del día que lleva a la Armadura.

## Fase 2: armadura (bloque 2, reglas de vida y cierre del día)

**D-047. Bonus de las tres misiones con un vigilante.** `RecordDailyMissions` (en `:domain:progression`, lanzado por `PanopliaApplication`) observa los mismos `CircuitStep` del Modo Monje (leer, orar, repasar, que son las tres misiones de Hoy) y, la primera vez del día que están todos hechos, emite `DailyMissionsCompleted`. Si el registro ya lo tiene para hoy, no lo repite (y `XpCalculator` lo cuenta una vez por día de todos modos). Solo corre con la app viva, pero las misiones solo se completan dentro de la app. Igual que en Hoy, "repasar" está hecho si no hay tarjetas vencidas. Bonus: 10 XP al Cinturón, a la Espada y a la Oración.

**D-048. XP del Modo Monje dentro del mismo evento.** `DailyMissionsCompleted.monkModeOnTime` es true si el Modo Monje está activado y las misiones se completan antes de su hora límite ese mismo día: 15 XP al Cinturón y 15 a la Oración (sección 8.5). Lo de "día sin abrir apps bloqueadas → Coraza" necesita registrar los intentos (`BlockAttempt`), que son de la Fase 2.5.

**D-049. Reglas de vida.** Tablas `life_rules` y `rule_checks` (Room v5). Quitar una regla la desactiva (`active = 0`) para conservar sus check-ins; máximo 5 activas (el spec recomienda 2-3) y 80 caracteres. El check-in nocturno se puede hacer a cualquier hora del día y corregir: cada guardado emite `LifeRulesCheckedIn(kept, total)` y el XP usa solo el último del día (10 XP por regla cumplida a la Coraza, tope de 30). No cumplir no resta. Vive en el módulo nuevo `:feature:liferules` (editar reglas y cierre del día); Ajustes y Hoy solo llevan a él por callbacks. La primera vez tiene un cuarto paso con tres campos opcionales.

**D-050. Columnas nuevas en `progress_events`.** `kept_count`, `rule_count` y `on_time` (nulas, AutoMigration 4 → 5), en lugar de reutilizar `minutes` o `has_note` con otro significado. El respaldo las lleva como campos opcionales.

## Fase 2: armadura (bloque 3, oración completa)

**D-051. Diario de oración en `:feature:prayer`.** Peticiones, gratitud e historial viven en una segunda pantalla (`prayer/journal`, con pestañas) y no en Orar, para que la pantalla del circuito matutino siga siendo solo temporizador, minutos y nota. Orar muestra una tarjeta con las peticiones pendientes que lleva al diario. Repositorio propio (`PrayerJournalRepository`) para no ampliar el contrato que usa el circuito; `PrayerRepository` solo gana `observeRecentLogs` para el historial.

**D-052. Peticiones respondidas.** Marcar una petición como respondida pide confirmación (con una nota opcional de cómo se respondió) y no se puede deshacer: el XP sale de un registro que solo se agrega. `PrayerAnswered` lleva el id de la petición y da 20 XP al Escudo una sola vez por petición, aunque el evento se repita (columna nueva `progress_events.request_id`, Room v6). Quitar una petición la archiva sin XP.

**D-053. Gratitud.** Cada entrada emite `GratitudeLogged`: 5 XP al Escudo, hasta 3 entradas por día. Se pueden borrar (para corregir errores), pero el XP ya ganado se queda; el tope diario evita abusar de eso.

## Fase 2: armadura (bloque 4, servicio y reflexión semanal)

**D-054. Tabla `weekly_entries` aparte.** En `weekly_goals` una fila significa "meta fijada para esa semana" (sin fila se usa la meta por defecto). Guardar ahí el servicio crearía filas con una meta inventada, así que la acción de servicio y la reflexión van en `weekly_entries` (Room v7). La columna `weekly_goals.service_action_done` queda sin uso; no se borra para no escribir una migración manual.

**D-055. Una vez por semana, corregible.** La acción de servicio (servir, reconciliar o compartir un versículo, con nota opcional) da 40 XP al Calzado y la reflexión semanal 40 XP al Yelmo, una vez por semana de lunes a domingo. Ambas se pueden corregir: el ViewModel solo emite el evento la primera vez y `XpCalculator` además cuenta un evento por semana. La fecha de "hecha" es la primera.

**D-056. "Esta semana" vive en `:feature:progress`.** Es el primer trozo de la revisión semanal de la Fase 3 (que añadirá retención, pieza más fuerte y más débil, y elegir versículos), así que no se creó un módulo aparte. Hoy tiene una sección «Esta semana» que lleva a ella. La pregunta de la reflexión rota entre cuatro según el número de semana del año.

## Ajustes tras la Fase 2

**D-057. Historial de XP de 5 actividades y cálculo fuera del hilo de la interfaz.** A petición del usuario, la Armadura muestra solo las últimas 5 actividades que dieron XP (`ArmorStatus.HISTORY_SIZE`); el dominio ya no pasa la lista completa a la interfaz. El historial no se guarda en ninguna tabla: sale del registro `progress_events`, que se sigue necesitando entero para calcular niveles y rango (D-043). Medido en el PC: con 20 136 eventos (unos 5 años de uso intenso) recalcular todo tarda unos 25 ms; en un teléfono modesto puede ser de 5 a 10 veces más. Como ese cálculo corría en el hilo de la interfaz, `ObserveArmorStatus` usa ahora `flowOn(dispatchers.default)`. Si algún día hiciera falta más, el siguiente paso es guardar totales por pieza y sumar solo los eventos nuevos.

## Fase 2.5: Modo Monje web

**D-058. Sitios web por la barra de direcciones.** El servicio de accesibilidad pasa a `canRetrieveWindowContent="true"` y escucha también `typeWindowContentChanged`, pero solo lee la pantalla de los navegadores conocidos (Chrome, Chrome Beta, Brave, Edge, Opera, Samsung Internet, Firefox, DuckDuckGo y el WebView Shell del emulador), buscando el id de su barra de direcciones (`BrowserAddressBar`). No lee nada más. Mientras la barra tiene el foco (el usuario escribe) se ignora. Los cambios dentro del navegador se revisan 700 ms después de una ráfaga de eventos, una vez por ráfaga, y además cada minuto. `SiteMatcher` normaliza el dominio (sin esquema, ruta ni «www.») y bloquea sus subdominios. Depende del diseño de cada navegador: una actualización puede romperlo (el spec lo advierte; la alternativa robusta sería un filtro local por VPN). Un sitio bloqueado muestra la misma pantalla de pausa que una app.

**D-059. Sesiones de enfoque.** 25, 50, 90 o 120 minutos (`ObserveFocusSession.DURATIONS_MINUTES`). Durante la sesión se bloquean todas las apps y sitios de la lista, tengan o no su horario activo y aunque su interruptor esté apagado: la lista es "lo que me distrae". No se puede cancelar ni empezar otra encima. Se puede empezar también durante el bloqueo matutino (solo añade fricción). Las esenciales siguen libres. El estado se calcula con la hora y la última sesión guardada (`focus_sessions`), así que sobrevive a reinicios.

**D-060. Intentos y día sin distracciones.** Cada vez que el servicio bloquea algo registra un `BlockAttempt` (app o sitio), como mucho uno por objetivo y minuto. «Esta semana» muestra el total y los 5 objetivos con más intentos. `RecordBlockFreeDays`, lanzado por `PanopliaApplication`, revisa al empezar cada día (con la app viva) el día anterior: si el servicio está activo, hay algo que bloquear (Modo Monje activado, apps o sitios en la lista) y no hubo intentos, emite `BlockFreeDay` (15 XP a la Coraza, una vez por día). Solo mira ayer: si la app no se abre un día, ese día no se evalúa. Como no se guarda cuándo se creó cada regla, una regla creada hoy cuenta para ayer.

**D-061. Room v8.** Tablas `site_rules`, `focus_sessions` y `block_attempts` (AutoMigration 7 → 8), incluidas en el respaldo.

## Fase 3: pulido (revisión semanal y recordatorios)

Por decisión del usuario, esta parte de la Fase 3 cubre solo la revisión semanal y los recordatorios. El calendario de constancia, las estadísticas, la pantalla Progreso y el tema visual se decidirán con el uso.

**D-062. Revisión semanal en la misma pantalla.** «Esta semana» pasa a llamarse «Revisión semanal» y suma un resumen y el plan de la próxima semana, sin módulo ni pestaña nuevos. **Retención:** repasos de lunes a domingo (zona del teléfono) calificados «Bien» o «Fácil» sobre el total; solo cuentan los repasos (`review_logs`), no las sesiones de aprendizaje; sin repasos no hay porcentaje. **Pieza más fuerte y más débil:** por XP ganado esta semana (lunes a hoy), no por nivel, porque la revisión habla de la semana; a igualdad gana la de más XP total (fuerte) o la de menos (débil). Sin XP en la semana no hay "más fuerte". La más débil lleva una sugerencia de cómo fortalecerla. **Revisión hecha:** cuando la próxima semana tiene meta guardada (el plan es el último paso). Hoy muestra la tarjeta «Revisión del domingo» solo los domingos. La revisión no da XP: el servicio y la reflexión ya lo dan.

**D-063. Recordatorio de la noche aparte.** Segunda alarma diaria con su propio receptor y código (`EveningReminder`), apagada por defecto, a las 21:00. Avisa solo si queda algo: el check-in de las reglas de vida (si hay reglas y no se hizo) y, los domingos, la revisión si la próxima semana no tiene plan. Canal de notificación propio («Recordatorio de la noche») para que el usuario pueda silenciar uno sin el otro. La lógica de programación se comparte con el recordatorio diario (`scheduleDailyAlarm`).

**D-064. Versículos elegidos para la semana (Room v9).** Tabla `planned_verses` (semana, versículo, orden); borrar el versículo lo quita del plan. Se pueden elegir tantos como la meta (1 a 5) entre los versículos nuevos o en aprendizaje; bajar la meta recorta la elección. La elección no obliga a nada: en esa semana la biblioteca los pone primero con la etiqueta «Elegido para esta semana» y se puede aprender cualquier otro. Guardar el plan fija la meta de esa semana (`weekly_goals`) y reemplaza la elección. AutoMigration 8 → 9 (también añade `settings.evening_reminder_*`); todo va en el respaldo.

## Nuevo UI (RPG oscuro y dorado)

**D-065. Sistema de diseño de `ref_assets/` en `:core:ui`.** El usuario dio dos mock-ups (`ui_mock-up-01.jpeg`, `ui_mock-up-02.jpeg`) y una especificación (`panoplia_ui_design_system.md`). El estilo `SOLO_LEVELING` pasa a ser ese sistema (fondo `#0B0B0E`, tarjetas `#121216` con borde `#2A2A32`, dorado `#F5C542` / `#FFD966`) y es el que usa la app; la paleta cian anterior, nunca usada, desaparece. `SOBER` se conserva como alternativa. Todos los roles de Material apuntan a los tokens (`PanopliaPalette`) para que los componentes estándar sigan el sistema sin tocarlos uno a uno. Tipografía Roboto (la especificación la admite y evita descargar fuentes) con la escala de la sección 2 mapeada a los roles de Material; radios 8 / 12 / 16; sin sombras. Íconos de trazo de `material-icons-extended`, expuestos solo a través de `PanopliaIcons` (la dependencia es de `:core:ui`; R8 quita los no usados en release). La app es siempre oscura: tema de ventana `Theme.Panoplia` con el fondo del sistema (sin destello claro al abrir) e íconos claros en las barras del sistema. Cuando los dos mock-ups difieren (Ajustes en lista o en tarjetas) manda el más reciente (`ui_mock-up-02`). Se aplica por bloques: 1) sistema y barra inferior; luego las pantallas de los mock-ups; al final, las pantallas sin mock-up con los mismos componentes.

**D-066. Hoy, Leer y Memorizar según los mock-ups; retrato e íconos de pieza propios.** El retrato del avatar es la imagen que el usuario dejó en `ref_assets/profile-1.jpg`, empaquetada en `:core:ui` (`RingedAvatar`) para que Armadura pueda reutilizarla. El anillo dorado muestra el avance al siguiente rango (`ArmorStatus.rankProgress`), contando el XP dentro de cada nivel: si contara solo niveles enteros, el anillo estaría vacío durante semanas al empezar. Los íconos de las piezas se dibujan a mano como `ImageVector` de trazo (`ArmorPieceIcons`) porque Material no tiene cinturón, coraza ni espada; la oración usa una vela («velando», v. 18). `:core:ui` no conoce `ArmorPieceId`, así que cada feature hace su propio `when` de pieza a ícono. En Hoy, la misión destacada en dorado es la misma que abre «Empezar sesión» (una sola fuente: `TodayUiState.nextAction`), y el botón queda justo después de las misiones del día, en la zona del pulgar, antes del cierre y la semana. Las etiquetas «STATS» y «Lectura y Quest» se copian del mock-up tal cual, por ser decisión del diseño del usuario.

**D-067. Armadura y Ajustes según el mock-up 02.** Ajustes sigue la versión en tarjetas del mock-up 02 (el más reciente) y no la lista con flechas del 01, porque así cada opción se edita en su sitio sin otra pantalla. La tarjeta de rango gana una barra con `rankProgress`, la misma medida que el anillo de Hoy, para que las dos pantallas cuenten lo mismo. Cada pieza muestra su ícono de `ArmorPieceIcons` aunque el mock-up no lo tenga: une la tarjeta con la cuadrícula «STATS» de Hoy. El historial va en una sola tarjeta con divisores, para que no se lea como parte de la lista de piezas. El selector − / + pasa a `:core:ui` (`Stepper`) para reutilizarlo en la revisión semanal (bloque 4).

**D-068. Pantallas sin mock-up con las reglas del sistema.** Las pantallas que el usuario no diseñó siguen las mismas reglas que las que sí: título de 28 con subtítulo (dorado cuando es la fecha o una hora límite), tarjetas `InfoCard` (destacada en dorado cuando algo está hecho o toca ahora), un solo `PrimaryButton` dorado por bloque y `SecondaryButton` para lo demás, `PanopliaTextField`, `XpProgressBar`, `Stepper` para cualquier − / +, íconos dentro de `IconBadge` y textos secundarios en 12 sp. El paso pendiente de una lista (misiones de Hoy, circuito del Modo Monje, reglas del cierre) usa siempre el mismo indicador circular. Se añadió `ChoiceChip` porque el `FilterChip` de Material, con el esquema dorado, quedaba del mismo color que una tarjeta destacada y no se veía elegido. El `PrimaryButton` desactivado pasa a dorado apagado: el gris pesaba más que el botón activo. Las acciones que quitan algo («Quitar», «Eliminar» del diario) van en texto neutro, y «Eliminar versículo» sigue en rojo por ser irreversible.

**D-069. Ícono de la app desde `ref_assets/icon-1.jpeg`.** Con `minSdk 26` basta un ícono adaptativo (`mipmap-anydpi-v26`); no hacen falta PNG heredados. La imagen del usuario ya tiene el escudo en el 55 % central sobre un fondo casi idéntico al del sistema (`#0B0B0D` frente a `#0B0B0E`), así que se usa entera como primer plano sin recortar: el escudo queda dentro de la zona segura de 66 dp en cualquier máscara (círculo, gota, cuadrado). El fondo es `@color/panoplia_background` para que el arranque de Android 12+ (que dibuja el ícono sobre el fondo de la ventana) no muestre un cuadro de otro tono. Se añade una capa monocroma (blanco con alfa según la luminancia: solo quedan los trazos dorados) para los íconos con tema de Android 13+. Las densidades (108, 162, 216, 324 y 432 px) se generaron con `System.Drawing` desde PowerShell (escalado bicúbico), porque el entorno no tiene PIL ni ImageMagick.

