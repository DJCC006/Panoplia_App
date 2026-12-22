package com.panoplia.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.panoplia.core.ui.R

/** Cronómetro con botón de iniciar o pausar y una línea de ayuda. */
@Composable
fun TimerCard(elapsedSeconds: Long, running: Boolean, hint: String, onToggle: () -> Unit) {
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60), style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
            FilledTonalButton(onClick = onToggle) {
                Text(stringResource(if (running) R.string.core_ui_timer_pause else R.string.core_ui_timer_start))
            }
        }
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
