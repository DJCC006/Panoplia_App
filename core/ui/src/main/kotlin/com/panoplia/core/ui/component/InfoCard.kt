package com.panoplia.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.panoplia.core.ui.theme.PanopliaSpacing

/**
 * Tarjeta del sistema de diseño (`PanopliaCard`): superficie de tarjeta, borde fino de 1 dp y
 * radio 16. [highlighted] la destaca con borde dorado y un fondo dorado muy oscuro (rango,
 * repasos pendientes, misión activa). Sin sombras: la profundidad sale del contraste.
 */
@Composable
fun InfoCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val container = if (highlighted) colors.primaryContainer else colors.surfaceVariant
    val border = BorderStroke(1.dp, if (highlighted) colors.primary else colors.outline)
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(PanopliaSpacing.CardPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = container, contentColor = colors.onSurface, border = border, content = body)
    } else {
        Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = container, contentColor = colors.onSurface, border = border, content = body)
    }
}
