package com.panoplia.core.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Círculo vacío (pendiente; dorado si es la misión activa) o relleno dorado con una marca (hecho). */
@Composable
fun CompletionIndicator(
    done: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    active: Boolean = false,
) {
    val color = MaterialTheme.colorScheme.primary
    val onColor = MaterialTheme.colorScheme.onPrimary
    val outline = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.minDimension * 0.08f
        val radius = this.size.minDimension / 2f - stroke
        if (done) {
            drawCircle(color = color, radius = radius)
            val w = this.size.width
            val h = this.size.height
            val check = Path().apply {
                moveTo(w * 0.30f, h * 0.52f)
                lineTo(w * 0.44f, h * 0.66f)
                lineTo(w * 0.71f, h * 0.38f)
            }
            drawPath(check, color = onColor, style = Stroke(width = stroke * 1.4f, cap = StrokeCap.Round))
        } else {
            drawCircle(color = outline, radius = radius, center = Offset(this.size.width / 2, this.size.height / 2), style = Stroke(width = stroke))
        }
    }
}
