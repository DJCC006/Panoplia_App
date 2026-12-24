package com.panoplia.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.panoplia.core.ui.R

/** Cronómetro centrado (40 / Bold, dígitos tabulares) con botón dorado y una línea de ayuda. */
@Composable
fun TimerCard(elapsedSeconds: Long, running: Boolean, hint: String, onToggle: () -> Unit) {
    InfoCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60), style = MaterialTheme.typography.displaySmall)
            if (running) {
                SecondaryButton(stringResource(R.string.core_ui_timer_pause), onClick = onToggle)
            } else {
                PrimaryButton(stringResource(R.string.core_ui_timer_start), onClick = onToggle)
            }
            Text(hint, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}
