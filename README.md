# Panoplia

> *«Vestíos de toda la armadura de Dios»* (Efesios 6:11). En griego, **panoplia** es la armadura completa.

Panoplia es una app personal para Android que convierte tres hábitos espirituales en una sola progresión visible: **leer, memorizar y orar**. Cada hábito fortalece una de las siete piezas de la armadura de Efesios 6:14-18, con niveles, XP y un rango global al estilo de un RPG, y con un Modo Monje que protege la mañana y la atención.

## Ficha rápida

| | |
| --- | --- |
| **Versión** | 0.11.0 (versionCode 11) |
| **Plataforma** | Android 8.0 o superior (API 26), compilada para API 36 |
| **Lenguaje** | Kotlin 2.2, 100 % Jetpack Compose |
| **Uso** | Personal; se instala por APK, sin Google Play |
| **Datos** | 100 % locales: sin red, sin cuentas, sin analítica |
| **Idioma** | Español |
| **Módulos Gradle** | 22 (app, core, domain, feature, platform, tests) |
| **Base de datos** | Room, esquema v9 con migraciones automáticas probadas |
| **Pruebas** | 235 pruebas unitarias en verde |
| **Estado** | Fases 0 a 2.5 completas; Fase 3 (pulido) y nuevo diseño visual hechos; en etapa de uso diario |

## Propósito

**Problema.** Los hábitos diarios se abandonan cuando no hay feedback visible, y los versículos memorizados se olvidan si no se repasan en el momento justo.

**Propuesta.** Una sesión diaria de unos 15 minutos que reúne:

- lectura bíblica con plan y racha;
- memorización con *active recall* y repetición espaciada (SM-2);
- oración con temporizador y diario;
- una progresión tipo *Solo Leveling* (rango, XP, misiones del día) que hace visible el avance;
- un Modo Monje que bloquea el teléfono por la mañana hasta completar lo básico y limita las apps y sitios que distraen.

**Principios**

1. Sesión diaria corta: unos 15 minutos o menos.
2. Offline y privada: notas, oraciones y datos de uso nunca salen del teléfono.
3. La gamificación sirve al hábito: sin castigos humillantes, y no cumplir algo nunca quita XP.
4. Cada pieza de la armadura sube por acciones concretas y medibles.
5. Modularidad en código, datos y reglas.

## Funcionalidades

### Hoy
- Retrato del jugador con un anillo dorado que muestra el avance hacia el siguiente rango.
- Cuadrícula **STATS** con el nivel de las siete piezas.
- Racha de lectura, misiones completadas y meta semanal.
- **Misiones del día:** leer, repasar y orar, más un versículo nuevo opcional. La misión que toca se destaca en dorado y «Empezar sesión» lleva directo a ella.
- Cierre del día (reglas de vida), servicio y reflexión de la semana, y los domingos la revisión semanal.

### Lectura
- **Planes:** libre, por libro (un capítulo al día) o la Biblia en un año (3 a 4 capítulos al día).
- Temporizador, minutos leídos y una nota opcional («¿Qué me dice hoy?»).
- **Racha diaria,** con bonus de XP cada 7 días.

### Memorización
- Biblioteca de versículos con categoría (verdad, justicia, paz, promesa, identidad, esperanza, oración), etapa y próximo repaso.
- **Sesión de aprendizaje en 5 pasos:**
  1. leer en voz alta;
  2. completar con un 25 % de palabras ocultas;
  3. completar con un 50 % de palabras ocultas;
  4. primeras letras;
  5. escribir de memoria, con comparación palabra por palabra.
- **Repaso espaciado SM-2:** de referencia a texto o de texto a referencia, con pista opcional. Al calificar (Otra vez, Difícil, Bien o Fácil) se muestra el intervalo que tocará.
- **Meta semanal** de versículos nuevos (1 a 5). Si hay más de 20 repasos pendientes, la app pausa los versículos nuevos.

### Oración
- Registro con temporizador opcional y nota privada.
- **Diario de oración:** peticiones (pendientes, respondidas o archivadas), entradas de gratitud e historial de sesiones.

### Reglas de vida y cierre del día
- De 2 a 3 compromisos personales (por ejemplo, «Hablar con verdad»).
- **Check-in nocturno:** marcas las reglas que cumpliste. Cada regla cumplida suma XP y no cumplir nunca resta.

### Revisión semanal
- **Resumen:** versículos aprendidos frente a la meta, retención de repasos (Bien o Fácil sobre el total), y la pieza más fuerte y la más débil con una sugerencia para reforzarla.
- **Acción de servicio semanal:** servir, reconciliarse o compartir un versículo.
- **Reflexión semanal:** «¿Qué te enseñó Dios esta semana sobre quién eres en Cristo?».
- **Plan de la próxima semana:** meta y versículos elegidos, que aparecen primero en la biblioteca.

### Armadura
- Rango global (E, D, C, B, A, S) en una medalla dorada, con nivel promedio, XP total, XP de hoy y avance al siguiente rango.
- Las siete piezas con su pasaje, nivel, barra de XP y cómo se gana XP en cada una.
- Las últimas actividades que dieron XP.

### Modo Monje
- **Bloqueo matutino:** el teléfono queda bloqueado desde una hora de inicio hasta completar el circuito (leer, orar y repasar) o hasta la hora límite.
  - Puedes fijar minutos mínimos de lectura y oración.
  - Puedes elegir apps permitidas.
  - Las llamadas, la alarma, la linterna y los Ajustes funcionan siempre.
- **Apps y sitios web bloqueados por horario,** con días de la semana. Los sitios se detectan leyendo la barra de direcciones de los navegadores conocidos.
- **Sesiones de enfoque** de 25, 50, 90 o 120 minutos que no se pueden cancelar.
- **Salida de emergencia:** espera obligatoria y una frase que hay que escribir completa.
- Registro privado de intentos de abrir lo bloqueado. Cada día sin intentos suma XP.

### Recordatorios
- **Recordatorio diario** (por defecto a las 6:00) si queda algo por leer o repasar, con un hábito ancla opcional («Después del café»).
- **Recordatorio de la noche** (por defecto a las 21:00) si falta el cierre del día y, los domingos, si falta la revisión semanal.

### Ajustes y datos
- Plan de lectura, meta semanal, recordatorios, reglas de vida, Modo Monje y versión bíblica por defecto.
- **Respaldo:** exportar e importar todos los datos en un archivo JSON validado.
- Primera vez guiada en cuatro pasos: bienvenida, plan, meta y reglas.

## Sistema de progresión

El XP no se guarda: se **recalcula siempre** desde un registro de eventos que solo crece. Si cambia una regla, todo el historial se reajusta solo. Subir del nivel *n* al *n + 1* cuesta 100 × *n* XP, y el rango depende del nivel promedio de las siete piezas:

| Rango | E | D | C | B | A | S |
| --- | --- | --- | --- | --- | --- | --- |
| **Nivel promedio** | 1 | 5 | 10 | 15 | 20 | 30 |

| Pieza (Efesios 6) | Cómo sube |
| --- | --- |
| **Cinturón de la verdad** (v. 14) | Lectura diaria (+20), nota de lectura (+5), cada semana de racha (+30), circuito del Modo Monje a tiempo |
| **Coraza de la justicia** (v. 14) | Reglas de vida cumplidas (+10 cada una, hasta 30 al día), día sin intentos de abrir lo bloqueado (+15), versículos de justicia dominados |
| **Calzado del evangelio de la paz** (v. 15) | Acción de servicio semanal (+40), versículos de paz dominados |
| **Escudo de la fe** (v. 16) | Oración respondida (+20), gratitud (+5, hasta 3 al día), versículos de promesa dominados |
| **Yelmo de la salvación** (v. 17) | Reflexión semanal (+40), versículos de identidad y esperanza dominados |
| **Espada del Espíritu** (v. 17) | Repaso correcto (+5), versículo aprendido (+30), versículo dominado (+100) |
| **Oración** (v. 18) | 2 XP por minuto de oración (hasta 60 al día), circuito del Modo Monje a tiempo |

Completar las tres misiones del día da +10 a cada pieza que entrenan. Todos los valores están en `XpRules` y se pueden ajustar.

## Stack tecnológico

| Capa | Tecnología |
| --- | --- |
| **Lenguaje** | Kotlin 2.2.21 (JVM 17) |
| **UI** | Jetpack Compose (BOM 2025.10.01), Material 3, Material Icons Extended |
| **Navegación** | Navigation Compose 2.9.5 |
| **Arquitectura** | MVVM con ViewModel y `StateFlow`, casos de uso en módulos de dominio Kotlin puro |
| **Inyección de dependencias** | Hilt 2.57.2 (KSP) |
| **Persistencia** | Room 2.7.2 (KSP), migraciones automáticas v1 → v9 |
| **Asincronía** | Kotlin Coroutines y Flow 1.10.2 |
| **Serialización** | kotlinx.serialization 1.9.0 (respaldo JSON) |
| **Plataforma** | `AlarmManager` (recordatorios exactos), notificaciones, `AccessibilityService` (Modo Monje) |
| **Build** | Gradle con Kotlin DSL, convention plugins en `build-logic`, version catalog, AGP 8.13.2 |
| **Pruebas** | JUnit 4, Turbine, kotlinx-coroutines-test, Robolectric 4.16, Room testing |

## Arquitectura

Arquitectura modular por capas. **Regla permanente:** una feature nunca depende de otra feature, y una prueba de arquitectura falla si ocurre. La lógica de negocio (SM-2, XP, niveles, rachas, reglas del bloqueo) vive en módulos Kotlin puros sin Android, escritos con pruebas primero. El detalle está en [ARCHITECTURE.md](ARCHITECTURE.md).

| Módulo | Contenido |
| --- | --- |
| `:app` | Punto de entrada, navegación, barra inferior, ensamblado Hilt, ícono |
| `:core:model` | Modelos, eventos de progreso, interfaces de repositorio |
| `:core:common` | Reloj y dispatchers inyectables |
| `:core:database` | Room: entidades, DAOs, repositorios, respaldo JSON |
| `:core:ui` | Sistema de diseño (paleta, tipografía, íconos) y componentes reutilizables |
| `:core:testing` | Dobles de prueba compartidos |
| `:domain:srs` | SM-2 detrás de `Scheduler`, meta semanal, ejercicios de recuerdo, retención |
| `:domain:reading` | Planes de lectura y libros de la Biblia |
| `:domain:progression` | Racha, XP, niveles, rango y estado de la armadura |
| `:domain:monkmode` | Estado del bloqueo, reglas de apps y sitios, sesiones de enfoque |
| `:feature:today` | Pantalla Hoy |
| `:feature:reading` | Lectura diaria |
| `:feature:memorization` | Biblioteca, editor, aprendizaje y repaso |
| `:feature:prayer` | Oración y diario de oración |
| `:feature:liferules` | Reglas de vida y cierre del día |
| `:feature:progress` | Revisión semanal |
| `:feature:armor` | Rango, siete piezas e historial de XP |
| `:feature:monkmode` | Circuito, salida de emergencia, ajustes del bloqueo |
| `:feature:settings` | Ajustes, respaldo y primera vez |
| `:platform:notifications` | Recordatorios de la mañana y de la noche |
| `:platform:blocker` | Servicio de accesibilidad que bloquea apps y sitios |
| `:tests:architecture` | Reglas de dependencia entre módulos |

## Diseño visual

Es un estilo RPG oscuro y dorado, basado en los mock-ups y la especificación de `ref_assets/`:

- **Colores:** fondo `#0B0B0E`, tarjetas `#121216` con borde fino `#2A2A32` y dorado `#F5C542` para lo importante.
- **Tipografía y formas:** Roboto con una escala fija; sin sombras, porque la profundidad sale del contraste.
- **Íconos:** las siete piezas tienen íconos de trazo propios.
- **Imagen:** el retrato del caballero es el avatar y el ícono de la app es un escudo con espada dorados.

Todas las pantallas usan los mismos componentes de `:core:ui`: tarjetas, botones, campos, barras de XP, selector − / + y chips. Las decisiones están en `docs/decisions.md` (D-065 a D-069).

## Privacidad

- La app no pide permiso de internet ni tiene cuentas ni analítica.
- La copia de seguridad del sistema está desactivada a propósito. El único respaldo es el JSON que exportas tú.
- **El Modo Monje** usa un servicio de accesibilidad solo para saber qué app está abierta y, en los navegadores, qué dominio se visita. No lee ni guarda el contenido de la pantalla.

## Calidad

- **235 pruebas unitarias:**
  - dominio: 114;
  - datos y migraciones: 38;
  - ViewModels y features: 58;
  - notificaciones: 14;
  - arquitectura: 10;
  - común: 1.
- Cada migración de Room se prueba contra el esquema exportado.
- La UI se verifica a mano en un emulador (API 36) con capturas; todavía no hay pruebas de UI automatizadas.

## Estado del proyecto

| Fase | Contenido | Estado |
| --- | --- | --- |
| 0 | Estructura, dominio SM-2, Room, pantalla Hoy | Completa |
| 1 | MVP: lectura, versículos, aprendizaje, repaso, meta, recordatorio, respaldo, primera vez | Completa |
| 1.5 | Modo Monje base: bloqueo matutino, apps por horario, oración | Completa |
| 2 | Armadura: XP, niveles, rango, reglas de vida, diario de oración, servicio y reflexión | Completa |
| 2.5 | Modo Monje web: sitios por horario, sesiones de enfoque, intentos | Completa |
| 3 | Pulido: revisión semanal, recordatorio de la noche, nuevo diseño visual, ícono | Hecho lo elegido |

**Pendiente:**
- Probarla en un teléfono real (recordatorios con el ahorro de batería del fabricante, permiso de accesibilidad, selector de archivos).
- Criterio de salida: dos semanas de uso diario.
- Con el uso se decidirá si hacen falta el calendario de constancia, las estadísticas y una pantalla de progreso.

El registro detallado está en [HANDOFF.md](HANDOFF.md).

## Instalar en el teléfono

1. En el teléfono, activa **Opciones de desarrollador → Depuración USB** y conéctalo por USB.
2. Instala o actualiza conservando los datos:
   ```
   adb install -r dist/panoplia-0.11.0.apk
   ```
   También puedes copiar el APK al teléfono y abrirlo, permitiendo «Instalar apps desconocidas».
3. **Después de instalar:**
   - Para que los recordatorios lleguen a tiempo, quita a Panoplia la optimización de batería en Ajustes del teléfono → Apps → Panoplia → Batería.
   - **Modo Monje:** en Ajustes del teléfono → Apps → Panoplia → menú ⋮, activa «Permitir ajustes restringidos». Después activa «Panoplia: Modo Monje» en Accesibilidad.
4. Exporta un respaldo JSON cada semana y guárdalo fuera del teléfono. Si desinstalas la app sin respaldo, los datos se pierden.

El APK está firmado con la clave de depuración, así que cada versión nueva se instala encima de la anterior sin perder datos. Desinstalar sí borra los datos.

## Compilar

**Requisitos:** JDK 17 o superior y Android SDK con `platforms;android-36` y `build-tools;36.0.0` (Android Studio los instala). La ruta del SDK va en `local.properties` (`sdk.dir=...`), que no se sube al repositorio.

```
./gradlew test                     # Todas las pruebas unitarias
./gradlew :tests:architecture:test # Solo las reglas de modularidad
./gradlew :app:assembleDebug       # APK en app/build/outputs/apk/debug/
```

En Windows, si el build falla porque un archivo está en uso, ejecuta `./gradlew --stop` y repite.

## Documentación

| Documento | Para qué |
| --- | --- |
| [PANOPLIA_SPEC.md](PANOPLIA_SPEC.md) | Especificación inicial: qué construir y con qué reglas |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Cómo está construido: módulos, dependencias, datos, convenciones |
| [HANDOFF.md](HANDOFF.md) | Estado actual, próximos pasos y registro de trabajo |
| [docs/decisions.md](docs/decisions.md) | Decisiones de desarrollo (D-001 a D-069) |
| `ref_assets/` | Mock-ups, especificación visual, retrato e ícono |
