package com.panoplia.feature.monkmode

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.extension.LockState
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.MissionCard
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.component.formatTime
import com.panoplia.core.ui.theme.PanopliaTheme
import com.panoplia.domain.monkmode.CircuitStepStatus
import com.panoplia.domain.monkmode.LockStatus
import com.panoplia.core.ui.component.PrimaryButton
import com.panoplia.core.ui.component.PanopliaTextField
import com.panoplia.core.ui.theme.PanopliaSpacing
import androidx.compose.foundation.layout.Row
import com.panoplia.core.ui.component.IconBadge
import com.panoplia.core.ui.icon.PanopliaIcons

@Composable
fun CircuitRoute(
    stepLabel: (String) -> CircuitStepLabel,
    onOpenStep: (String) -> Unit,
    onClose: () -> Unit,
    viewModel: CircuitViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val phrase = stringResource(R.string.monkmode_emergency_phrase)
    CircuitScreen(
        state = state,
        stepLabel = stepLabel,
        onOpenStep = onOpenStep,
        onClose = onClose,
        onStartEmergency = viewModel::startEmergency,
        onPhraseChange = viewModel::onPhraseChange,
        onConfirmEmergency = { viewModel.confirmEmergency(phrase) },
        onCancelEmergency = viewModel::cancelEmergency,
    )
}

@Composable
internal fun CircuitScreen(
    state: CircuitUiState,
    stepLabel: (String) -> CircuitStepLabel,
    onOpenStep: (String) -> Unit,
    onClose: () -> Unit,
    onStartEmergency: () -> Unit,
    onPhraseChange: (String) -> Unit,
    onConfirmEmergency: () -> Unit,
    onCancelEmergency: () -> Unit,
) {
    val status = state.status
    if (status == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = PanopliaSpacing.ScreenHorizontal, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (status.isLocked) {
            ScreenHeader(
                title = stringResource(R.string.monkmode_locked_title),
                subtitle = stringResource(R.string.monkmode_locked_subtitle, formatTime(status.config.deadline)),
                accentSubtitle = true,
            )
        } else {
            ScreenHeader(
                title = stringResource(R.string.monkmode_unlocked_title),
                subtitle = stringResource(
                    when {
                        status.emergencyExit -> R.string.monkmode_unlocked_emergency
                        status.steps.all { it.done } -> R.string.monkmode_unlocked_done
                        else -> R.string.monkmode_unlocked_time
                    },
                ),
            )
        }
        // El primer paso pendiente va en dorado, como la misión que toca en Hoy.
        val current = status.steps.firstOrNull { !it.done }?.id
        status.steps.forEach { step ->
            val label = stepLabel(step.id)
            MissionCard(
                title = label.title,
                detail = label.detail,
                done = step.done,
                stateDescription = stringResource(if (step.done) R.string.monkmode_step_done else R.string.monkmode_step_pending),
                onClick = { onOpenStep(step.id) },
                active = step.id == current,
            )
        }
        if (status.isLocked) {
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconBadge(PanopliaIcons.Lock, size = 36.dp)
                    Text(stringResource(R.string.monkmode_always_allowed), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                }
            }
            TextButton(onClick = onStartEmergency, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.monkmode_emergency), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            PrimaryButton(stringResource(R.string.monkmode_continue), onClick = onClose, modifier = Modifier.fillMaxWidth())
        }
    }

    state.emergency?.let { EmergencyDialog(it, onPhraseChange, onConfirmEmergency, onCancelEmergency) }
}

@Composable
private fun EmergencyDialog(emergency: EmergencyState, onPhraseChange: (String) -> Unit, onConfirm: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.monkmode_emergency)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.monkmode_emergency_explanation))
                if (!emergency.canConfirm) {
                    Text(
                        pluralStringResource(R.plurals.monkmode_emergency_wait, emergency.secondsLeft, emergency.secondsLeft),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Text(stringResource(R.string.monkmode_emergency_write, stringResource(R.string.monkmode_emergency_phrase)))
                PanopliaTextField(
                    value = emergency.typed,
                    singleLine = false,
                    onValueChange = onPhraseChange,
                    label = null,
                    isError = emergency.mismatch,
                    supportingText = if (emergency.mismatch) stringResource(R.string.monkmode_emergency_mismatch) else null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = onConfirm, enabled = emergency.canConfirm) { Text(stringResource(R.string.monkmode_emergency_confirm)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.monkmode_emergency_cancel)) } },
    )
}

@Preview(showBackground = true)
@Composable
private fun CircuitPreview() {
    PanopliaTheme(darkTheme = false) {
        CircuitScreen(
            state = CircuitUiState(
                LockStatus(LockState.LOCKED, MonkModeConfig(enabled = true), listOf(CircuitStepStatus("a", true), CircuitStepStatus("b", false)), emergencyExit = false),
            ),
            stepLabel = { CircuitStepLabel("Leer", "Pasaje de hoy") },
            onOpenStep = {}, onClose = {}, onStartEmergency = {}, onPhraseChange = {}, onConfirmEmergency = {}, onCancelEmergency = {},
        )
    }
}
