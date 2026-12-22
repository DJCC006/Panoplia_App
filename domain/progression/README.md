# :domain:progression

Kotlin puro. Racha (Fase 1) y, desde la Fase 2, XP, niveles y rango: `XpCalculator`
convierte el registro de `ProgressEvent` en premios de XP según `XpRules`; `LevelCurve`
y `Rank` dan el nivel de cada pieza y el rango global; `ObserveArmorStatus` lo junta todo.
El XP no se guarda: se recalcula desde los eventos (ver D-043 en `docs/decisions.md`).
