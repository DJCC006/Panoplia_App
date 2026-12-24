# Panoplia

App personal para Android que une lectura diaria, memorización de versículos y oración en una sola progresión (la Armadura de Dios, Efesios 6:10-18). Especificación completa: [PANOPLIA_SPEC.md](PANOPLIA_SPEC.md). Arquitectura modular: [ARCHITECTURE.md](ARCHITECTURE.md). Registro de trabajo y estado actual: [HANDOFF.md](HANDOFF.md). Decisiones de desarrollo: [docs/decisions.md](docs/decisions.md).

## Estado

- **Fase 0** (estructura, dominio SM-2, Room, pantalla Hoy): completada.
- **Fase 1** (MVP): lectura con plan y racha, biblioteca de versículos, sesión de aprendizaje, repaso SM-2, meta semanal, ajustes, recordatorio diario, respaldo JSON y flujo de primera vez. Desarrollo completo; falta el criterio de salida (2 semanas de uso diario).
- **Fase 1.5** (Modo Monje base): bloqueo matutino hasta completar el circuito, apps bloqueadas por horario, válvulas de seguridad y registro básico de oración. Desarrollo completo; falta probarlo en un teléfono real.
- **Fase 2** (armadura): desarrollo completo; falta su criterio de salida (2 semanas de uso). Incluye: XP calculado desde los eventos de progreso, niveles, siete piezas, rango E-S, pantalla Armadura, reglas de vida con cierre del día, bonus de las tres misiones, XP del Modo Monje, diario de oración (peticiones, gratitud, historial) y servicio y reflexión semanal.
- **Fase 2.5** (Modo Monje web): desarrollo completo. Sitios web bloqueados por horario (leyendo la barra de direcciones de los navegadores conocidos), sesiones de enfoque que no se pueden cancelar, intentos registrados y XP por día sin distracciones. Falta probarlo con Chrome en un teléfono real.
- **Fase 3** (pulido): en curso. Hecho: revisión semanal completa (retención, pieza más fuerte y más débil, plan de la próxima semana con meta y versículos) y recordatorio de la noche (cierre del día y revisión del domingo). El calendario de constancia, las estadísticas y el tema visual se decidirán con el uso.

El detalle está en [HANDOFF.md](HANDOFF.md).

## Requisitos

- JDK 17 o superior.
- Android SDK con `platforms;android-36` y `build-tools;36.0.0` (Android Studio lo instala). La ruta va en `local.properties` (`sdk.dir=...`, no se sube al repositorio). Sin SDK solo se compilan los módulos Kotlin puros; ver `docs/decisions.md` (D-004).

## Comandos

```
./gradlew test                     # Pruebas unitarias (dominio, arquitectura y, con SDK, ViewModels y DAOs)
./gradlew :tests:architecture:test # Solo las reglas de modularidad
./gradlew :app:assembleDebug       # APK de depuración (requiere Android SDK)
```

## Módulos

| Módulo | Contenido |
| --- | --- |
| `:app` | Punto de entrada, navegación, ensamblado Hilt |
| `:core:model` | Modelos, eventos de progreso, interfaces de repositorio y de extensión |
| `:core:testing` | Dobles de prueba compartidos |
| `:core:common` | Reloj y dispatchers inyectables |
| `:core:database` | Room: entidades, DAOs, repositorios |
| `:core:ui` | Tema intercambiable (sobrio / Solo Leveling) y componentes |
| `:domain:srs` | SM-2 detrás de `Scheduler`, meta semanal, ejercicios de recuerdo |
| `:domain:reading` | Plan de lectura y libros de la Biblia |
| `:domain:monkmode` | Estado del bloqueo y reglas de qué se bloquea |
| `:domain:progression` | Racha, XP, niveles y rango |
| `:feature:today` | Pantalla Hoy |
| `:feature:reading` | Lectura diaria |
| `:feature:memorization` | Biblioteca, aprendizaje y repaso |
| `:feature:settings` | Ajustes, respaldo y primera vez |
| `:feature:prayer` | Registro de oración con temporizador y diario (peticiones, gratitud, historial) |
| `:feature:monkmode` | Circuito, salida de emergencia y ajustes del bloqueo |
| `:feature:armor` | Rango, siete piezas y últimas 5 actividades con XP |
| `:feature:liferules` | Reglas de vida y cierre del día |
| `:feature:progress` | Esta semana: servicio y reflexión (la revisión completa es de la Fase 3) |
| `:platform:notifications` | Recordatorio diario: alarma y notificación |
| `:platform:blocker` | Servicio de accesibilidad que bloquea apps |
| `:tests:architecture` | Reglas de dependencia entre módulos |

Regla permanente: una feature nunca depende de otra feature. La prueba de arquitectura falla si ocurre.
