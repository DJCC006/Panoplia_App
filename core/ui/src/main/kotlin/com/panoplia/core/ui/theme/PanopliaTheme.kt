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
