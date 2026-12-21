# Panoplia

App personal para Android que une lectura diaria, memorización de versículos y oración en una sola progresión (la Armadura de Dios, Efesios 6:10-18). Especificación completa: [PANOPLIA_SPEC.md](PANOPLIA_SPEC.md). Arquitectura modular: [ARCHITECTURE.md](ARCHITECTURE.md). Registro de trabajo y estado actual: [HANDOFF.md](HANDOFF.md). Decisiones de desarrollo: [docs/decisions.md](docs/decisions.md).

## Estado

Fase 0 (diseño y estructura):

- [x] Proyecto Kotlin + Compose con los módulos de la sección 2.1
- [x] Hilt, Room y catálogo de versiones (`gradle/libs.versions.toml`, convention plugins en `build-logic/`)
- [x] Prueba de arquitectura (`:tests:architecture`)
- [x] `:domain:srs`: SM-2 simplificado y política de versículos nuevos, con pruebas
- [x] Modelo de datos inicial (Verse, Card, ReviewLog, ReadingLog), Room v1 con esquema exportado
- [x] Pantalla *Hoy* (Compose, con datos reales de lectura, repasos y racha)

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
| `:core:common` | Reloj y dispatchers inyectables |
| `:core:database` | Room: entidades, DAOs, repositorios |
| `:core:ui` | Tema intercambiable (sobrio / Solo Leveling) y componentes |
| `:domain:srs` | SM-2 detrás de `Scheduler`, meta semanal y control de carga |
| `:domain:progression` | Racha (Fase 1); XP, niveles y rangos (Fase 2) |
| `:feature:today` | Pantalla Hoy |
| `:feature:*` (resto) | Vacíos hasta su fase |
| `:platform:blocker` | Vacío hasta la Fase 1.5 |
| `:tests:architecture` | Reglas de dependencia entre módulos |

Regla permanente: una feature nunca depende de otra feature. La prueba de arquitectura falla si ocurre.
