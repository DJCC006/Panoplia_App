# Panoplia: especificación inicial

> Documento de arranque para desarrollo con Claude Code. Describe qué construir, en qué orden y con qué reglas de arquitectura. Los valores numéricos (XP, plazos, intervalos) son iniciales y deben ser configurables, no fijos en el código.

## 0. Instrucciones para el agente de desarrollo

- Lee este documento completo antes de escribir código.
- Construye por fases (sección 12). No empieces una fase sin que la anterior compile y pase sus pruebas.
- Respeta la arquitectura modular (sección 2). Es una regla del proyecto, no una sugerencia: ningún módulo de feature depende de otro módulo de feature.
- La lógica de dominio (repaso espaciado, XP, niveles) es Kotlin puro, sin dependencias de Android, y se desarrolla con pruebas unitarias primero.
- Todo texto visible al usuario va en recursos de strings (español por defecto).
- Todos los datos son locales. No hay red, cuentas ni analítica.
- Ante una decisión no cubierta aquí, elige la opción más simple que respete la modularidad y déjala anotada en `docs/decisions.md`.

## 1. Visión

**Panoplia** (palabra griega para "armadura completa", Efesios 6:11) es una app personal para Android que convierte tres hábitos espirituales, leer, memorizar y orar, en una sola progresión visible. Cada hábito fortalece una pieza de la armadura de Efesios 6:14-18.

- **Problema:** los hábitos diarios se abandonan sin feedback visible, y los versículos memorizados se olvidan sin repaso espaciado.
- **Propuesta:** lectura diaria con racha, memorización con active recall y spaced repetition, progresión tipo *Solo Leveling* (rango, XP, misiones) y un Modo Monje que bloquea el teléfono hasta completar el circuito básico.
- **Usuario inicial:** el propio desarrollador. Uso personal, instalación por APK, sin publicar en Google Play por ahora.

**Principios de diseño**

1. Sesión diaria de unos 15 minutos o menos.
2. Offline y privada: notas, oraciones y datos de uso no salen del dispositivo.
3. La gamificación sirve al hábito: sin castigos humillantes, con rachas protegibles.
4. Cada pieza de la armadura sube por acciones concretas y medibles.
5. Modularidad en código, datos y reglas (sección 2).

## 2. Arquitectura modular (regla permanente)

La app debe mantenerse modular en todo momento. Cada funcionalidad es un módulo con una frontera clara, de modo que se pueda añadir, cambiar o quitar sin tocar el resto.

### 2.1 Estructura de módulos Gradle

```
:app                          # Punto de entrada, navegación, ensamblado de DI. Sin lógica de negocio.
:core:model                   # Modelos de dominio y eventos (Kotlin puro)
:core:common                  # Utilidades, resultados, dispatchers
:core:database                # Room: entidades, DAOs, migraciones
:core:ui                      # Tema, componentes Compose reutilizables
:domain:srs                   # Algoritmo de repaso (SM-2), Kotlin puro
:domain:progression           # XP, niveles, rangos, reglas de XP, Kotlin puro
:feature:today                # Pantalla Hoy y misiones del día
:feature:reading              # Lectura diaria, plan, racha
:feature:memorization         # Biblioteca de versículos, aprendizaje, repaso
:feature:prayer               # Registro de oración (Fase 2)
:feature:armor                # Siete piezas, rango global (Fase 2)
:feature:progress             # Estadísticas, calendario, revisión semanal
:feature:settings             # Ajustes, respaldo JSON
:feature:monkmode             # Configuración y pantallas del Modo Monje (Fase 1.5+)
:platform:blocker             # Servicio de accesibilidad, overlay, alarmas (Android específico)
```

### 2.2 Reglas de dependencia

1. `:feature:*` solo depende de `:core:*` y `:domain:*`. **Nunca de otro `:feature:*`.**
2. `:domain:*` es Kotlin puro: sin `android.*`, sin Room, sin Compose.
3. `:platform:blocker` se usa solo a través de interfaces definidas en `:core:model` (por ejemplo `BlockerController`). Ninguna feature importa clases concretas del servicio de accesibilidad.
4. `:app` ensambla todo con inyección de dependencias (Hilt) y es el único lugar que conoce las implementaciones concretas.
5. Los módulos se comunican por **interfaces e eventos**, no por referencias directas.

### 2.3 Mecanismos de extensión (para no acoplar)

- **Eventos de progreso:** cada feature emite `ProgressEvent` (por ejemplo `ReadingCompleted`, `ReviewGraded`, `VerseMastered`, `PrayerLogged`). `:domain:progression` los consume y escribe `XpEvent`. Una feature nueva solo emite eventos; no toca el sistema de XP.
- **Reglas de XP declarativas:** el XP por evento y la curva de niveles viven en configuración (`xp_rules`), no en el código de cada feature. Cambiar el balance no requiere tocar features.
- **Circuito del día:** el Modo Monje no conoce lectura, oración ni repaso. Consulta una interfaz `CircuitStep { id, isCompleted(): Flow<Boolean> }`. Cada feature registra su paso. Agregar un cuarto paso al circuito no modifica el Modo Monje.
- **Piezas de la armadura:** cada pieza es un registro de datos (`ArmorPiece`) con sus fuentes de XP. Añadir o cambiar una pieza es cambiar datos, no estructura.
- **Fuente de texto bíblico:** interfaz `VerseSource`. La implementación inicial lee versículos que el usuario pega o importa. Se puede añadir otra fuente sin cambiar la memorización.
- **Tema visual:** el estilo (sobrio o tipo *Solo Leveling*) vive en `:core:ui` como tema intercambiable.

### 2.4 Patrón dentro de cada feature

Arquitectura de capas con flujo unidireccional: `UI (Compose) → ViewModel → UseCase → Repository (interfaz)`. El estado de pantalla es un único objeto inmutable expuesto como `StateFlow`. La implementación de cada repositorio vive en `:core:database` (o en `:platform:*`) y se enlaza en `:app`.

### 2.5 Pruebas

- `:domain:*`: pruebas unitarias exhaustivas (SM-2, XP, niveles, rachas).
- Cada feature: pruebas de ViewModel con repositorios falsos.
- `:core:database`: pruebas de DAOs y migraciones.
- Una regla de arquitectura automatizada (por ejemplo con un test que revise `build.gradle`) debe fallar si una feature depende de otra.

## 3. Pilares y módulos funcionales

| Módulo | Qué hace | Fase |
| --- | --- | --- |
| Lectura diaria | Plan de lectura, marcar como leído, racha, nota de una línea | MVP |
| Memorización | Biblioteca de versículos, sesiones de aprendizaje y repaso espaciado | MVP |
| Meta semanal | Cuántos versículos nuevos aprender esta semana y progreso | MVP |
| Ajustes y datos | Versión bíblica, recordatorio, exportar e importar respaldo JSON | MVP |
| Modo Monje (base) | Bloqueo matutino y bloqueo de apps por horario | 1.5 |
| Armadura y XP | Siete piezas con nivel, rango global, historial de XP | 2 |
| Oración | Registro de sesiones y peticiones, temporizador opcional | 2 |
| Misiones y estadísticas | Misiones diarias, calendario de constancia, retención | 2 |
| Modo Monje (sitios web) | Bloqueo de sitios, sesiones de enfoque, intentos registrados | 2.5 |

## 4. Sistema de progresión: la Armadura de Dios (Efesios 6:14-18)

Siete "stats" con nivel propio, alimentados por hábitos medibles.

| Pieza | Pasaje | Qué entrena | Cómo gana XP |
| --- | --- | --- | --- |
| Cinturón de la verdad | v. 14 | Conocimiento y constancia | Leer el pasaje del día; bonus por racha |
| Coraza de la justicia | v. 14 | Integridad y carácter | Cumplir tus 2-3 "reglas de vida" (check-in nocturno) |
| Calzado del evangelio de la paz | v. 15 | Preparación y servicio | Una acción semanal: servir, reconciliar o compartir un versículo |
| Escudo de la fe | v. 16 | Confianza y perseverancia | Versículos de promesas dominados; entradas de gratitud u oraciones respondidas |
| Yelmo de la salvación | v. 17 | Mente e identidad | Versículos de identidad y esperanza dominados; reflexión semanal |
| Espada del Espíritu | v. 17 | La Palabra memorizada | Cada repaso correcto y cada versículo dominado, de cualquier categoría |
| Oración | v. 18 | Comunicación con Dios | Sesiones de oración registradas (minutos o peticiones) |

**Conexión con la memorización:** cada versículo lleva una categoría (verdad, promesa, identidad, paz, etc.). Al dominarlo, su XP va a la pieza correspondiente y además a la Espada.

**Reglas iniciales de XP y nivel (todo configurable)**

- Lectura del día: 20 XP. Repaso correcto: 5 XP. Versículo nuevo aprendido: 30 XP. Versículo dominado: 100 XP. Oración de 10 minutos: 20 XP.
- XP para subir del nivel n al n+1: `100 × n`.
- **Rango global (E a S):** sale del nivel promedio de las siete piezas. E de nivel 1 a 4, D de 5 a 9, C de 10 a 14, B de 15 a 19, A de 20 a 29, S desde 30.
- **Misión diaria:** leer, repasar y orar. Completar las tres da un bonus. No hay castigo por fallar: una "racha congelada" por semana y un modo de recuperación tras un descanso largo.
- El XP se guarda como **registro de eventos** (`XpEvent`, solo se agrega). Los niveles se calculan a partir del registro, así se pueden recalcular si cambian las reglas.

## 5. Memorización: active recall y spaced repetition

Etapas de un versículo: **Nuevo → Aprendizaje** (mismo día) **→ Repaso** (intervalos crecientes) **→ Dominado** (intervalo de 60 días o más).

**Sesión de aprendizaje (primer día)**

| Paso | Modo | Qué hace el usuario |
| --- | --- | --- |
| 1 | Leer en voz alta | Lee el versículo y su referencia 3 veces |
| 2 | Cloze 25% | Completa palabras ocultas (una de cada cuatro) |
| 3 | Cloze 50% | Lo mismo con la mitad oculta |
| 4 | Primeras letras | Solo ve la inicial de cada palabra |
| 5 | Escribir de memoria | Lo escribe entero; la app compara y marca errores |

**Repaso espaciado**

- Cada repaso es active recall: el usuario ve la referencia o un inicio y debe producir el texto. A veces se alterna el sentido inverso (ve el texto, dice la referencia).
- Calificación tras cada intento: **Otra vez, Difícil, Bien, Fácil**.
- **MVP:** SM-2 simplificado. "Otra vez" reinicia a 1 día; las demás multiplican el intervalo por un factor de facilidad propio de cada tarjeta. Implementado en `:domain:srs` detrás de una interfaz `Scheduler`, para poder cambiar a FSRS después.

**Meta semanal y control de carga**

- Meta inicial: 2 versículos nuevos por semana, ajustable de 1 a 5. Cuenta el versículo cuando termina su sesión de aprendizaje.
- Con más de 20 repasos pendientes, la app pausa los versículos nuevos hasta ponerse al día.

## 6. Lectura diaria y hábito

- **Plan de lectura:** libre, por libro, o Biblia en un año. El plan solo sugiere el pasaje de hoy; el usuario lo marca como leído.
- **Registro:** pasaje, minutos y una nota de una línea ("¿qué me dice hoy?"). La nota es opcional pero da XP extra.
- **Versión mínima:** un día difícil cuenta con solo 5 minutos o un capítulo corto, para que la racha sobreviva.
- **Racha:** días seguidos con lectura. Una racha congelada por semana protege un día fallado.
- **Recordatorio:** a hora fija, atado a un hábito existente.
- **Calendario de constancia:** cuadrícula tipo GitHub.

## 7. Ciclo diario y revisión semanal

**Ciclo diario (unos 15 minutos)**

1. Pantalla *Hoy*: tres misiones, leer, repasar y orar.
2. Lectura (5-10 min).
3. Repaso (3-5 min): tarjetas que vencen hoy.
4. Versículo nuevo (opcional, 3-5 min): solo si no se llegó a la meta semanal y no hay exceso de repasos.
5. Oración: registrar la sesión, con temporizador opcional.
6. Cierre: check-in de reglas de vida, XP del día y estado de la racha.

**Revisión semanal (domingo, 5 minutos)**

- Versículos nuevos aprendidos contra la meta.
- Retención: porcentaje de repasos en "Bien" o "Fácil".
- Pieza de la armadura más fuerte y más débil.
- Elegir los versículos de la próxima semana y fijar la meta.
- Marcar la acción de servicio de la semana (calzado de la paz).

## 8. Modo Monje

### 8.1 Funciones

1. **Bloqueo matutino:** desde una hora fija (por ejemplo 5:00) el teléfono queda bloqueado, salvo Panoplia y una lista permitida, hasta completar el circuito básico: lectura, oración y repaso.
2. **Bloqueo de distracciones:** lista de apps y sitios web (Instagram, páginas en Chrome) con horarios o con sesiones de duración fija que no se pueden cancelar a mitad.

### 8.2 Circuito del bloqueo matutino

1. A la hora fijada el teléfono pasa a *Bloqueado* y Panoplia muestra el circuito pendiente.
2. **Lectura:** temporizador mínimo (por ejemplo 5 minutos) y marcar como leído.
3. **Oración:** temporizador mínimo (por ejemplo 5 minutos).
4. **Repaso:** terminar todas las tarjetas vencidas del día.
5. Con los tres pasos hechos, el teléfono pasa a *Desbloqueado*, el usuario gana un bonus de XP y el bloqueo de distracciones sigue su horario normal.

Máquina de estados: `Idle → Locked → Unlocked`. El estado se recalcula a partir de la hora, el circuito y la configuración, no se confía en un valor guardado.

### 8.3 Válvulas de seguridad (obligatorias)

- Llamadas, alarma y linterna siempre permitidas; la lista es editable.
- **Desbloqueo automático** a una hora límite (por ejemplo 9:00), para no quedar atrapado por un error o una urgencia.
- **Salida de emergencia con fricción:** esperar 60 segundos y escribir una frase de compromiso. Queda registrada y ese día no da el bonus.
- Tras reiniciar el teléfono, la app recalcula el estado que corresponde a la hora.
- Ningún bloqueo es infalible: el usuario siempre puede revocar permisos. El diseño busca fricción, no imposibilidad.

### 8.4 Decisiones técnicas para Android (uso personal, sin publicar)

- **Detección de apps y sitios:** servicio de accesibilidad que detecta el cambio de app y puede leer la dirección que muestra Chrome. Al no publicar en Google Play no aplica su política de accesibilidad.
- **Bloqueo:** al detectar una app o sitio bloqueado, se lanza una pantalla de bloqueo propia encima. Alternativa más simple para el MVP: consultar las estadísticas de uso periódicamente (más lento, permisos menos invasivos).
- **Sitios web:** leer la barra de direcciones depende del diseño de Chrome y puede romperse con actualizaciones. Alternativa más robusta: filtro local de dominios por VPN. Empezar con accesibilidad.
- **Hora exacta (5:00):** alarma exacta del sistema, servicio en primer plano y receptor que reaplique el estado al encender el teléfono.
- **Instalación por APK:** desde Android 13 los permisos de accesibilidad quedan restringidos hasta permitirlos a mano en la información de la app (una sola vez).
- **Batería:** desactivar la optimización de batería para Panoplia; algunos fabricantes matan servicios en segundo plano.

### 8.5 Integración con la armadura

- Circuito completado antes de la hora límite: XP al Cinturón de la verdad y a la Oración.
- Día sin abrir apps bloqueadas: XP a la Coraza de la justicia.
- En *Progreso* se muestran los intentos de abrir cada app bloqueada. Los datos se quedan en el teléfono.

### 8.6 Fases del Modo Monje

1. **Fase 1.5:** bloqueo matutino y bloqueo de apps por horario.
2. **Fase 2.5:** bloqueo de sitios web, sesiones de enfoque e intentos registrados.
3. **Después:** contacto de confianza con código de desbloqueo y fricción extra para desinstalar.

## 9. Pantallas y flujo de usuario

| Pantalla | Contenido |
| --- | --- |
| Hoy | Tres misiones del día, racha, XP del día, botón "empezar sesión" |
| Leer | Pasaje del plan, temporizador, marcar leído, nota de una línea |
| Memorizar | Cola de repasos, sesión de aprendizaje, biblioteca con categorías y estado de cada versículo |
| Armadura | Figura con las siete piezas, nivel de cada una, rango global, historial de XP |
| Progreso | Calendario de constancia, retención, meta semanal, revisión del domingo |
| Ajustes | Versión bíblica, plan de lectura, recordatorio, reglas de vida, Modo Monje, exportar e importar respaldo |

**Flujo de primera vez:** elegir plan de lectura, definir meta semanal (empieza en 2), escribir 2-3 reglas de vida, agregar el primer versículo y hacer su sesión de aprendizaje.

## 10. Modelo de datos (Room)

| Entidad | Campos clave |
| --- | --- |
| Verse | referencia, texto, versión, categoría, pieza de armadura asociada |
| Card | verso, etapa, fecha de vencimiento, intervalo, factor de facilidad, repeticiones, fallos |
| ReviewLog | tarjeta, fecha, calificación, modo de recall, duración |
| ReadingLog | fecha, pasaje, minutos, nota |
| PrayerLog | fecha, minutos, nota o petición |
| HabitRule y HabitCheck | regla de vida; si se cumplió cada día |
| WeeklyGoal | semana, meta de versículos nuevos, logrados, acción de servicio hecha |
| XpEvent | fecha, pieza, cantidad, origen (registro de eventos; los niveles se calculan de aquí) |
| BlockRule | tipo (app o sitio), identificador, horario o duración, activo |
| BlockAttempt | fecha, objetivo bloqueado (para estadísticas locales) |
| Settings | versión bíblica, plan de lectura, hora del recordatorio, hora del Modo Monje, hora límite |

Notas: respaldo y restauración mediante un archivo JSON versionado. Migraciones de Room desde la primera versión. Cada módulo posee sus entidades y expone solo su repositorio.

## 11. Stack

- **Plataforma:** Android nativo, solo para Android, sin publicar por ahora.
- **Lenguaje y UI:** Kotlin, Jetpack Compose.
- **Datos:** Room (SQLite local). Sin servidor.
- **Inyección de dependencias:** Hilt.
- **Asincronía:** corrutinas y Flow.
- **Build:** Gradle con módulos (sección 2) y catálogo de versiones (`libs.versions.toml`).
- **Pruebas:** JUnit, Turbine para Flow, pruebas de Room.
- **Texto bíblico:** RVR1960 y NVI tienen derechos de autor. Para uso personal, el usuario escribe o pega sus versículos (`VerseSource` manual). Si algún día se publica, usar versiones de dominio público (por ejemplo Reina-Valera 1909, verificar licencia) o un proveedor con licencia.
- **Si algún día se quiere iPhone:** el bloqueo se reescribiría con la Screen Time API. La lógica de dominio (`:domain:*`) debe mantenerse libre de Android para poder portarla.

## 12. Roadmap por fases

Los plazos son estimados para una persona que programa en ratos libres.

1. **Fase 0, diseño (1 semana):** cerrar decisiones abiertas, dibujar pantallas *Hoy*, *Leer* y *Memorizar*, crear el proyecto Kotlin con Compose y la estructura de módulos vacía.
2. **Fase 1, MVP (3 a 4 semanas):** lectura con racha, biblioteca de versículos, sesión de aprendizaje, repaso SM-2, meta semanal, respaldo JSON. *Criterio de salida:* se usa todos los días durante 2 semanas.
3. **Fase 1.5, Modo Monje base (2 semanas):** bloqueo matutino y bloqueo de apps por horario, con las válvulas de seguridad.
4. **Fase 2, armadura (3 semanas):** XP, niveles, siete piezas, rango global, misiones diarias, oración, reglas de vida. *Criterio de salida:* las reglas de XP se sienten justas tras 2 semanas.
5. **Fase 2.5, Modo Monje web:** bloqueo de sitios, sesiones de enfoque, intentos registrados.
6. **Fase 3, pulido (2 semanas):** estadísticas, calendario de constancia, revisión semanal, recordatorios, tema visual tipo *Solo Leveling*.
7. **Fase 4, extras (sin fecha):** FSRS, sincronización, compartir con amigos, versiones bíblicas con licencia.

### Primeros pasos (Fase 0)

- [ ] Crear el proyecto Kotlin + Compose en Android Studio con los módulos de la sección 2.1 (vacíos).
- [ ] Configurar Hilt, Room y el catálogo de versiones.
- [ ] Añadir la prueba de arquitectura que impida dependencias entre `:feature:*`.
- [ ] Implementar `:domain:srs` (SM-2) con pruebas antes de cualquier interfaz.
- [ ] Definir el modelo de datos inicial (Verse, Card, ReviewLog, ReadingLog) y sus migraciones.
- [ ] Dibujar la pantalla *Hoy*.

## 13. Decisiones abiertas y riesgos

| Decisión | Estado |
| --- | --- |
| Plataforma | Decidido: Android nativo (Kotlin con Jetpack Compose), sin publicar por ahora |
| Nombre | Decidido: Panoplia |
| Versión bíblica | Pegar los versículos propios en el MVP |
| Tono de la gamificación | Muy *Solo Leveling* o sobrio; usar un tema visual intercambiable y decidir tras unas semanas de uso |
| Alcance | Solo para el usuario hasta la Fase 3 |
| Idioma de la interfaz | Español primero |

**Riesgos**

- **Querer construir todo a la vez:** la armadura es lo más llamativo, pero sin lectura y repaso que funcionen no hay XP que ganar. Terminar la Fase 1 primero.
- **Que el XP trivialice la lectura:** mantener la nota reflexiva y la revisión semanal como parte central.
- **Acumulación de repasos:** el tope de 20 pendientes y el modo de recuperación existen por esto.
- **Reglas de XP desbalanceadas:** guardar XP como eventos y reglas en configuración permite recalcular.
- **Fragilidad del bloqueo:** actualizaciones de Chrome o del fabricante pueden romper la detección. Aislar todo en `:platform:blocker` detrás de interfaces.
- **Quedar atrapado por el bloqueo:** las válvulas de seguridad (sección 8.3) son obligatorias antes de usar el Modo Monje a diario.
