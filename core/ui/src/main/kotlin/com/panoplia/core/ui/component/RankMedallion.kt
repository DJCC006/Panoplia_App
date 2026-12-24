package com.panoplia.core.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.panoplia.core.ui.theme.PanopliaPalette

/**
 * Medalla dorada con la letra del rango (tarjeta de rango de Armadura): moneda con degradado,
 * un anillo interior fino y la letra en oscuro, como en el mock-up 02.
 */
@Composable
fun RankMedallion(letter: String, modifier: Modifier = Modifier, size: Dp = 64.dp) {
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                val r = this.size.minDimension / 2
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PanopliaPalette.AccentGoldGlow, PanopliaPalette.AccentGoldPrimary, PanopliaPalette.AccentGoldPrimary.copy(red = 0.75f, green = 0.56f, blue = 0.16f)),
                        center = Offset(center.x - r * 0.3f, center.y - r * 0.3f),
                        radius = r * 1.6f,
                    ),
                    radius = r,
                )
                drawCircle(
                    color = PanopliaPalette.TextOnGold.copy(alpha = 0.35f),
                    radius = r * 0.8f,
                    style = Stroke(width = r * 0.05f),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter,
            color = PanopliaPalette.TextOnGold,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.42f).sp,
            style = MaterialTheme.typography.headlineSmall,
        )
    }
}
