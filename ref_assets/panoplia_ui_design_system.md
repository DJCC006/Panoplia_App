# Panoplia — Sistema de Diseño UI (RPG Dark & Gold)

> **Propósito:** Especificación visual estructurada para implementación en **Jetpack Compose** (`:core:ui`) y uso como contexto de diseño para IA.  
> **Estilo:** *Minimalist Dark RPG* — Oscuro, sobrio, elegante y gamificado (inspirado en *Solo Leveling* y *Habitica*, pero sin saturación visual).

---

## 1. Paleta de Colores (Color Tokens)

| Token (Compose) | Hex | Rol / Uso |
| :--- | :--- | :--- |
| `BackgroundPrimary` | `#0B0B0E` | Fondo principal de todas las pantallas (`Scaffold` background). |
| `SurfaceCard` | `#121216` | Superficie de tarjetas, contenedores de misiones, inputs y modales. |
| `BorderSubtle` | `#2A2A32` | Contornos de tarjetas (`1.dp`), divisores horizontales y bordes de inputs inactivos. |
| `AccentGoldPrimary` | `#F5C542` | Acento principal: botones CTA primarios, barras de progreso de XP, switches activos, indicador de navegación activa. |
| `AccentGoldGlow` | `#FFD966` | Estado activo/enfocado, bordes de tarjetas destacadas (ej. tarjeta de Rango, botón *Repasar ahora*), íconos seleccionados. |
| `TextPrimary` | `#F5F5F7` | Títulos, encabezados, valores numéricos y contenido principal. |
| `TextSecondary` | `#9A9AA6` | Subtítulos, referencias bíblicas, metadatos, etiquetas de XP y estado inactivo de la barra de navegación. |
| `TextOnGold` | `#0B0B0E` | Texto e íconos colocados sobre fondos `AccentGoldPrimary` (`#F5C542`). |

### Reglas de Color y Contraste
- **Jerarquía de profundidad:** No usar sombras elevadas tradicionales; la profundidad se logra mediante el contraste entre `BackgroundPrimary` (`#0B0B0E`), `SurfaceCard` (`#121216`) y un borde fino `BorderSubtle` (`#2A2A32`).
- **Uso del dorado:** Reservar `#F5C542` y `#FFD966` únicamente para elementos interactivos principales, progreso (XP, rachas) y elementos destacados (como el Rango global o la misión activa).

---

## 2. Tipografía (Typography Scale)

**Familia tipográfica recomendada:** Sans-serif geométrica y limpia (`Inter`, `Plus Jakarta Sans` o `Roboto` por defecto en Android).

| Rol | Peso (`FontWeight`) | Tamaño (`sp`) | Altura de línea | Color por defecto | Ejemplo de uso |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Display / Título de Pantalla** | `Bold` (700) | `28 sp` | `34 sp` | `TextPrimary` (`#F5F5F7`) | *"Hoy"*, *"Leer"*, *"Memorizar"*, *"Armadura"*, *"Ajustes"* |
| **Encabezado de Sección** | `SemiBold` (600) | `18 sp` | `24 sp` | `TextPrimary` (`#F5F5F7`) | *"Misiones del Día"*, *"Las siete piezas"*, *"Biblioteca"* |
| **Título de Tarjeta** | `SemiBold` (600) | `15 sp` | `20 sp` | `TextPrimary` (`#F5F5F7`) | *"Cinturón de la verdad"*, *"Leer"*, *"Plan de lectura"* |
| **Cuerpo / Descripción** | `Regular` (400) | `14 sp` | `20 sp` | `TextPrimary` / `TextSecondary` | *"Pasaje del día pendiente"*, descripciones de ajustes |
| **Botón Primario (CTA)** | `Bold` (700) | `14 sp` | `20 sp` | `TextOnGold` (`#0B0B0E`) | *"Empezar Sesión"*, *"Marcar como leído"*, *"Exportar"* |
| **Etiquetas y Metadatos** | `Medium` (500) | `12 sp` | `16 sp` | `TextSecondary` (`#9A9AA6`) | *"Efesios 6:14-18"*, *"70 / 100 XP para el siguiente nivel"* |
| **Temporizador (Display)** | `Bold` (700) | `40 sp` | `46 sp` | `TextPrimary` (`#F5F5F7`) | `"00:00"` en la pantalla *Leer* (usar dígitos tabulares `tnum`) |

---

## 3. Forma, Espaciado y Elevación

- **Radios de esquina (`RoundedCornerShape`):**
  - Tarjetas principales y contenedores: `16.dp`
  - Botones primarios y secundarios: `12.dp` (o `24.dp` tipo píldora en CTAs principales como *"Empezar Sesión"*)
  - Inputs de texto (`OutlinedTextField`): `12.dp`
  - Etiquetas / Chips (ej. *"Promesa"*, *"En repaso"*): `8.dp`
- **Espaciado base:** Sistema de cuadrícula de `4.dp` / `8.dp`.
  - Padding horizontal de pantalla: `16.dp`
  - Separación entre tarjetas: `12.dp`
  - Padding interno de tarjetas: `16.dp`
  - Separación entre secciones: `24.dp`
- **Bordes:** `1.dp solid #2A2A32` para tarjetas estándar; `1.dp solid #F5C542` o `#FFD966` para tarjetas destacadas o enfocadas.

---

## 4. Especificación de Componentes Clave

### Tarjetas (`PanopliaCard`)
- Fondo `#121216`, borde `1.dp` `#2A2A32`, radio `16.dp`.
- **Variante Destacada:** Borde `1.dp` `#F5C542` (usada en la tarjeta de **Rango E** en *Armadura*, **1 versículo por repasar** en *Memorizar* y el campo **Pasaje** activo en *Leer*).

### Botones
- **Primario (`PrimaryButton`):** Fondo `#F5C542`, texto `#0B0B0E` en `Bold`, altura mínima `48.dp`.
- **Secundario (`SecondaryButton`):** Fondo transparente o `#121216`, borde `1.dp` `#F5C542` o `#2A2A32`, texto `#F5C542` o `#F5F5F7`.

### Barras de Progreso (XP y Metas)
- Track (fondo): `#2A2A32`, altura `6.dp`–`8.dp`, extremos redondeados (`CircleShape`).
- Indicador (relleno): `#F5C542` (o gradiente sutil de `#F5C542` a `#FFD966`).

### Barra de Navegación Inferior (`BottomNavigationBar`)
- Fondo `#0B0B0E` con borde superior `1.dp` `#2A2A32`.
- 5 ítems con ícono de trazo limpio (`24.dp`) y etiqueta (`11 sp`):
  1. `Hoy`
  2. `Leer`
  3. `Memorizar`
  4. `Armadura`
  5. `Ajustes`
- **Estado activo:** Ícono y texto en `#F5C542`.
- **Estado inactivo:** Ícono y texto en `#9A9AA6`.

---

## 5. Notas de Implementación para Jetpack Compose (`:core:ui`)

```kotlin
// Paleta base en Compose
val PanopliaDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF5C542),
    onPrimary = Color(0xFF0B0B0E),
    primaryContainer = Color(0xFF1F1B10),
    onPrimaryContainer = Color(0xFFFFD966),
    background = Color(0xFF0B0B0E),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF121216),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF1A1A20),
    onSurfaceVariant = Color(0xFF9A9AA6),
    outline = Color(0xFF2A2A32)
)
```