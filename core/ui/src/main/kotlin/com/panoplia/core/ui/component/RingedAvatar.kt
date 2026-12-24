package com.panoplia.core.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.panoplia.core.ui.R
import com.panoplia.core.ui.theme.PanopliaPalette

/**
 * Retrato del jugador dentro de un anillo de progreso dorado con un brillo suave detrás (Hoy).
 * [progress] (0–1) llena el anillo desde arriba en sentido horario. El retrato es el caballero
 * de `ref_assets` (D-066).
 */
@Composable
fun RingedAvatar(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    ringWidth: Dp = 4.dp,
) {
    val track = MaterialTheme.colorScheme.outline
    val gold = MaterialTheme.colorScheme.primary
    val sweep = 360f * progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                val stroke = ringWidth.toPx()
                // Brillo dorado difuso dentro del anillo: no se sale del tamaño del componente.
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PanopliaPalette.AccentGoldGlow.copy(alpha = 0.18f), PanopliaPalette.AccentGoldGlow.copy(alpha = 0f)),
                        center = center,
                        radius = this.size.minDimension / 2,
                    ),
                    radius = this.size.minDimension / 2,
                )
                val inset = stroke / 2
                val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
                drawArc(track, 0f, 360f, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke))
                if (sweep > 0f) {
                    drawArc(gold, -90f, sweep, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.core_ui_avatar_knight),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .padding(ringWidth + 6.dp)
                .clip(CircleShape)
                .border(1.dp, track, CircleShape),
        )
    }
}
