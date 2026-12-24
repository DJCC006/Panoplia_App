package com.panoplia.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun style(size: Int, lineHeight: Int, weight: FontWeight, letterSpacing: Double = 0.0, features: String? = null) = TextStyle(
    fontFamily = FontFamily.Default, // Roboto en Android (el sistema de diseño lo admite).
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
    fontFeatureSettings = features,
)

/** Dígitos de ancho fijo: temporizadores, XP y contadores no "bailan" al cambiar. */
private const val TABULAR = "tnum"

/**
 * Escala tipográfica del sistema de diseño (sección 2), mapeada a los roles de Material:
 * - `headlineLarge`: título de pantalla (28 / Bold).
 * - `titleLarge`: encabezado de sección (18 / SemiBold).
 * - `titleMedium`: título de tarjeta (15 / SemiBold).
 * - `bodyMedium`: cuerpo (14 / Regular); `bodyLarge` un poco mayor para textos destacados.
 * - `labelLarge`: botones (14 / Bold).
 * - `labelMedium`: etiquetas y metadatos (12 / Medium).
 * - `displaySmall`: temporizador (40 / Bold, dígitos tabulares).
 * - `headlineSmall`: valores de estadísticas (20 / Bold, dígitos tabulares).
 */
val PanopliaTypography = Typography(
    displayLarge = style(48, 56, FontWeight.Bold, features = TABULAR),
    displayMedium = style(44, 52, FontWeight.Bold, features = TABULAR),
    displaySmall = style(40, 46, FontWeight.Bold, features = TABULAR),
    headlineLarge = style(28, 34, FontWeight.Bold),
    headlineMedium = style(24, 30, FontWeight.Bold),
    headlineSmall = style(20, 26, FontWeight.Bold, features = TABULAR),
    titleLarge = style(18, 24, FontWeight.SemiBold),
    titleMedium = style(15, 20, FontWeight.SemiBold),
    titleSmall = style(14, 20, FontWeight.SemiBold),
    bodyLarge = style(15, 22, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    bodySmall = style(12, 16, FontWeight.Normal),
    labelLarge = style(14, 20, FontWeight.Bold, letterSpacing = 0.1),
    labelMedium = style(12, 16, FontWeight.Medium),
    labelSmall = style(11, 16, FontWeight.Medium),
)

/** Radios (sección 3): chips 8, botones y campos 12, tarjetas 16. */
val PanopliaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

/** Espaciado del sistema de diseño (cuadrícula de 4 / 8 dp). */
object PanopliaSpacing {
    val ScreenHorizontal = 16.dp
    val BetweenCards = 12.dp
    val CardPadding = 16.dp
    val BetweenSections = 24.dp
}
