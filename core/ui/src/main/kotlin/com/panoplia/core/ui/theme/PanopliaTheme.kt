package com.panoplia.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Estilo visual intercambiable (sección 2.3). La decisión entre sobrio y tipo
 * Solo Leveling se toma tras unas semanas de uso; cambiarla no toca las features.
 */
enum class PanopliaVisualStyle { SOBER, SOLO_LEVELING }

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

/** Siempre oscuro: azul profundo con acentos cian y violeta. */
private val SoloLeveling = darkColorScheme(
    primary = Color(0xFF5CC8FF),
    onPrimary = Color(0xFF00263A),
    primaryContainer = Color(0xFF0B3A57),
    onPrimaryContainer = Color(0xFFCDEBFF),
    secondary = Color(0xFFB69CFF),
    onSecondary = Color(0xFF2A1060),
    secondaryContainer = Color(0xFF3B2A73),
    onSecondaryContainer = Color(0xFFE8DDFF),
    background = Color(0xFF070B14),
    onBackground = Color(0xFFDDE6F3),
    surface = Color(0xFF0D1422),
    onSurface = Color(0xFFDDE6F3),
    surfaceVariant = Color(0xFF1A2436),
    onSurfaceVariant = Color(0xFFA9B6CA),
    tertiary = Color(0xFF7FE0C9),
    onTertiary = Color(0xFF003829),
    tertiaryContainer = Color(0xFF00513D),
    onTertiaryContainer = Color(0xFF9CF7E2),
    surfaceDim = Color(0xFF070B14),
    surfaceBright = Color(0xFF24304A),
    surfaceContainerLowest = Color(0xFF05080F),
    surfaceContainerLow = Color(0xFF0B111D),
    surfaceContainer = Color(0xFF101827),
    surfaceContainerHigh = Color(0xFF162033),
    surfaceContainerHighest = Color(0xFF1C2840),
    outline = Color(0xFF3C4B63),
)

fun colorSchemeFor(style: PanopliaVisualStyle, darkTheme: Boolean): ColorScheme = when (style) {
    PanopliaVisualStyle.SOBER -> if (darkTheme) SoberDark else SoberLight
    PanopliaVisualStyle.SOLO_LEVELING -> SoloLeveling
}

@Composable
fun PanopliaTheme(
    style: PanopliaVisualStyle = PanopliaVisualStyle.SOBER,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = colorSchemeFor(style, darkTheme),
        content = content,
    )
}
