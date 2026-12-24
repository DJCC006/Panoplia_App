package com.panoplia.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ícono dentro de un recuadro elevado con borde fino (el libro de «Plan de lectura»).
 * [accent] lo pinta en dorado sobre fondo dorado oscuro (el premio de «Repasar ahora»).
 */
@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    accent: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.size(size),
        shape = MaterialTheme.shapes.small,
        color = if (accent) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (accent) colors.primary else colors.onSurfaceVariant,
        border = BorderStroke(1.dp, if (accent) colors.primary.copy(alpha = 0.5f) else colors.outline),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(size * 0.55f))
        }
    }
}
