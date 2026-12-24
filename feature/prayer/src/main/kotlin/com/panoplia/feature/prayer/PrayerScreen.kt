package com.panoplia.feature.prayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.component.TimerCard
import com.panoplia.core.ui.theme.PanopliaTheme
import com.panoplia.core.ui.component.PrimaryButton
import com.panoplia.core.ui.component.SecondaryButton
import com.panoplia.core.ui.component.PanopliaTextField
import com.panoplia.core.ui.theme.PanopliaSpacing
import com.panoplia.core.ui.component.CompletionIndicator
import com.panoplia.core.ui.component.IconBadge
import com.panoplia.core.ui.icon.PanopliaIcons
import androidx.compose.foundation.layout.Row

const val PRAYER_ROUTE = "prayer"
const val PRAYER_JOURNAL_ROUTE = "prayer/journal"

/** Orar y su diario. [onBack] sale de Orar; dentro del diario, "atrás" vuelve a Orar. */
fun NavGraphBuilder.prayerScreen(navController: NavController, onBack: () -> Unit) {
    composable(PRAYER_ROUTE) {
        PrayerRoute(onBack = onBack, onOpenJournal = { navController.navigate(PRAYER_JOURNAL_ROUTE) { launchSingleTop = true } })
    }
    composable(PRAYER_JOURNAL_ROUTE) { PrayerJournalRoute(onBack = { navController.popBackStack() }) }
}

@Composable
fun PrayerRoute(onBack: () -> Unit, onOpenJournal: () -> Unit, viewModel: PrayerViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PrayerScreen(state, viewModel::onMinutesChange, viewModel::onNoteChange, viewModel::toggleTimer, viewModel::save, onOpenJournal, onBack)
}

@Composable
fun PrayerScreen(
    state: PrayerUiState,
    onMinutesChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onToggleTimer: () -> Unit,
    onSave: () -> Unit,
    onOpenJournal: () -> Unit,
    onBack: () -> Unit,
) {
    if (state.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = PanopliaSpacing.ScreenHorizontal, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(PanopliaSpacing.BetweenCards),
    ) {
        ScreenHeader(title = stringResource(R.string.prayer_title), subtitle = stringResource(R.string.prayer_subtitle))
        if (state.todayMinutes > 0) {
            InfoCard(highlighted = true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CompletionIndicator(done = true, size = 28.dp)
                    Text(pluralStringResource(R.plurals.prayer_today, state.todayMinutes, state.todayMinutes), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        TimerCard(
            elapsedSeconds = state.elapsedSeconds,
            running = state.timerRunning,
            hint = if (state.requiredMinutes > 0) {
                pluralStringResource(R.plurals.prayer_lock_hint, state.requiredMinutes, state.requiredMinutes)
            } else {
                stringResource(R.string.prayer_timer_hint)
            },
            onToggle = onToggleTimer,
        )
        if (state.error == PrayerError.TIMER_REQUIRED) {
            Text(stringResource(R.string.prayer_error_timer), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        PanopliaTextField(
            value = state.minutes,
            onValueChange = onMinutesChange,
            label = stringResource(R.string.prayer_minutes_label),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = state.error == PrayerError.MINUTES_INVALID,
            supportingText = if (state.error == PrayerError.MINUTES_INVALID) stringResource(R.string.prayer_error_minutes) else null,
            modifier = Modifier.fillMaxWidth(),
        )
        PanopliaTextField(
            value = state.note,
            singleLine = false,
            onValueChange = onNoteChange,
            label = stringResource(R.string.prayer_note_label),
            supportingText = stringResource(R.string.prayer_note_hint),
            modifier = Modifier.fillMaxWidth(),
        )
        PrimaryButton(stringResource(R.string.prayer_save), onClick = onSave, enabled = !state.saving, icon = PanopliaIcons.Check, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        InfoCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(PanopliaIcons.Prayer, size = 36.dp)
                Text(stringResource(R.string.journal_title), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                if (state.pendingRequests > 0) {
                    pluralStringResource(R.plurals.prayer_journal_pending, state.pendingRequests, state.pendingRequests)
                } else {
                    stringResource(R.string.prayer_journal_description)
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SecondaryButton(stringResource(R.string.prayer_journal_open), onClick = onOpenJournal, modifier = Modifier.padding(top = 4.dp))
        }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.prayer_action_back)) }
    }
}

@Preview(showBackground = true)
@Composable
private fun PrayerPreview() {
    PanopliaTheme(darkTheme = false) {
        PrayerScreen(PrayerUiState(loading = false, todayMinutes = 5, elapsedSeconds = 130, pendingRequests = 2), {}, {}, {}, {}, {}, {})
    }
}
