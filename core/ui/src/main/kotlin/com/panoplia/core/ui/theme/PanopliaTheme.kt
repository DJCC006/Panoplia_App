package com.panoplia.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Estilo visual intercambiable (sección 2.3). [SOLO_LEVELING] es el sistema de diseño
 * «RPG oscuro y dorado» de `ref_assets/panoplia_ui_design_system.md` y es el que usa la app
 * (D-065). [SOBER] (pergamino y bronce) se conserva como alternativa; cambiar de estilo no
 * toca las features.
 */
enum class PanopliaVisualStyle { SOBER, SOLO_LEVELING }

/** Tokens del sistema de diseño RPG oscuro y dorado (`ref_assets/panoplia_ui_design_system.md`). */
object PanopliaPalette {
    val BackgroundPrimary = Color(0xFF0B0B0E)
    val SurfaceCard = Color(0xFF121216)
    /** Superficie un poco más clara: diálogos, menús y campos sobre tarjetas. */
    val SurfaceRaised = Color(0xFF1A1A20)
    val BorderSubtle = Color(0xFF2A2A32)
    val AccentGoldPrimary = Color(0xFFF5C542)
    val AccentGoldGlow = Color(0xFFFFD966)
    /** Fondo dorado muy oscuro para tarjetas destacadas y chips seleccionados. */
    val GoldContainer = Color(0xFF1F1B10)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF9A9AA6)
    val TextOnGold = Color(0xFF0B0B0E)
    /** Errores y acciones destructivas: rojo suave, reservado para momentos que lo merecen. */
    val Danger = Color(0xFFE5484D)
}

private val SoberLight = lightColorScheme(
    primary = Color(0xFF7A5A2B),          // bronce
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF3E2C4),
    onPrimaryContainer = Color(0xFF2A1A00),
    secondary = Color(0xFF5E6B4E),        // olivo
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1EACF),
    onSecondaryContainer = Color(0xFF1B2310),
    background = Color(0xFFFBF8F2),       // pergamino
    onBackground = Color(0xFF1F1B16),
    surface = Color(0xFFFBF8F2),
    onSurface = Color(0xFF1F1B16),
    surfaceVariant = Color(0xFFEDE4D6),
    onSurfaceVariant = Color(0xFF4D4639),
    tertiary = Color(0xFF8A5A44),         // terracota
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDBCD),
    onTertiaryContainer = Color(0xFF341100),
    surfaceDim = Color(0xFFDED7CC),
    surfaceBright = Color(0xFFFBF8F2),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F1E8),
    surfaceContainer = Color(0xFFF1EADF),
    surfaceContainerHigh = Color(0xFFEBE3D6),
    surfaceContainerHighest = Color(0xFFE6DDCF),
    outline = Color(0xFF7F7667),
)

private val SoberDark = darkColorScheme(
    primary = Color(0xFFE6C38E),
    onPrimary = Color(0xFF422C05),
    primaryContainer = Color(0xFF5D4218),
    onPrimaryContainer = Color(0xFFF3E2C4),
    secondary = Color(0xFFC4CEB3),
    onSecondary = Color(0xFF2E3823),
    secondaryContainer = Color(0xFF454F38),
    onSecondaryContainer = Color(0xFFE1EACF),
    background = Color(0xFF17130E),
    onBackground = Color(0xFFEBE1D6),
    surface = Color(0xFF17130E),
    onSurface = Color(0xFFEBE1D6),
    surfaceVariant = Color(0xFF4D4639),
    onSurfaceVariant = Color(0xFFD0C5B4),
    tertiary = Color(0xFFF0B8A0),
    onTertiary = Color(0xFF502417),
    tertiaryContainer = Color(0xFF6D3A2C),
    onTertiaryContainer = Color(0xFFFFDBCD),
    surfaceDim = Color(0xFF17130E),
    surfaceBright = Color(0xFF3E3832),
    surfaceContainerLowest = Color(0xFF120E09),
    surfaceContainerLow = Color(0xFF1F1B16),
    surfaceContainer = Color(0xFF231F1A),
    surfaceContainerHigh = Color(0xFF2E2924),
    surfaceContainerHighest = Color(0xFF39342E),
    outline = Color(0xFF999080),
)

/**
 * RPG oscuro y dorado. Todos los roles de Material apuntan a los tokens para que los
 * componentes estándar (campos, diálogos, chips, interruptores) sigan el sistema sin
 * configurarlos uno a uno. La profundidad sale del contraste fondo / tarjeta / borde, no de
 * sombras.
 */
private val DarkGold = with(PanopliaPalette) {
    darkColorScheme(
        primary = AccentGoldPrimary,
        onPrimary = TextOnGold,
        primaryContainer = GoldContainer,
        onPrimaryContainer = AccentGoldGlow,
        inversePrimary = Color(0xFF7A5A10),
        secondary = AccentGoldGlow,
        onSecondary = TextOnGold,
        secondaryContainer = GoldContainer,
        onSecondaryContainer = AccentGoldGlow,
        tertiary = AccentGoldGlow,
        onTertiary = TextOnGold,
        tertiaryContainer = GoldContainer,
        onTertiaryContainer = AccentGoldGlow,
        background = BackgroundPrimary,
        onBackground = TextPrimary,
        surface = BackgroundPrimary,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceCard,
        onSurfaceVariant = TextSecondary,
        surfaceTint = Color.Transparent,
        inverseSurface = TextPrimary,
        inverseOnSurface = BackgroundPrimary,
        error = Danger,
        onError = TextPrimary,
        errorContainer = Color(0xFF2A1215),
        onErrorContainer = Color(0xFFFFB4B6),
        outline = BorderSubtle,
        outlineVariant = BorderSubtle,
        scrim = Color(0xCC000000),
        surfaceBright = SurfaceRaised,
        surfaceDim = BackgroundPrimary,
        surfaceContainerLowest = BackgroundPrimary,
        surfaceContainerLow = SurfaceCard,
        surfaceContainer = SurfaceCard,
        surfaceContainerHigh = SurfaceRaised,
        surfaceContainerHighest = SurfaceRaised,
    )
}

fun colorSchemeFor(style: PanopliaVisualStyle, darkTheme: Boolean): ColorScheme = when (style) {
    PanopliaVisualStyle.SOBER -> if (darkTheme) SoberDark else SoberLight
    PanopliaVisualStyle.SOLO_LEVELING -> DarkGold
}

/** El estilo que usa la app (D-065). */
val DefaultVisualStyle = PanopliaVisualStyle.SOLO_LEVELING

@Composable
fun PanopliaTheme(
    style: PanopliaVisualStyle = DefaultVisualStyle,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = colorSchemeFor(style, darkTheme),
        typography = PanopliaTypography,
        shapes = PanopliaShapes,
        content = content,
    )
}
