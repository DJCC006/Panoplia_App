package com.panoplia.feature.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.panoplia.core.model.ReadingLog
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.theme.PanopliaTheme
import com.panoplia.domain.reading.PlanSuggestion
import java.time.LocalDate

const val READING_ROUTE = "reading"

fun NavGraphBuilder.readingScreen() {
    composable(READING_ROUTE) { ReadingRoute() }
}

@Composable
fun ReadingRoute(viewModel: ReadingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReadingScreen(
        state = state,
        onPassageChange = viewModel::onPassageChange,
        onMinutesChange = viewModel::onMinutesChange,
        onNoteChange = viewModel::onNoteChange,
        onToggleTimer = viewModel::toggleTimer,
        onMarkAsRead = viewModel::markAsRead,
    )
}

@Composable
fun ReadingScreen(
    state: ReadingUiState,
    onPassageChange: (String) -> Unit,
    onMinutesChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onToggleTimer: () -> Unit,
    onMarkAsRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader(title = stringResource(R.string.reading_title))
        PlanCard(state.suggestion)

        val log = state.todayLog
        if (log != null) {
            DoneCard(log)
        } else {
            ReadingForm(state, onPassageChange, onMinutesChange, onNoteChange, onToggleTimer, onMarkAsRead)
        }
    }
}

@Composable
private fun PlanCard(suggestion: PlanSuggestion) {
    InfoCard {
        Text(stringResource(R.string.reading_plan_label), style = MaterialTheme.typography.labelLarge)
        when (suggestion) {
            PlanSuggestion.Free -> Text(stringResource(R.string.reading_plan_free), style = MaterialTheme.typography.bodyLarge)
            PlanSuggestion.Completed -> Text(stringResource(R.string.reading_plan_completed), style = MaterialTheme.typography.bodyLarge)
            is PlanSuggestion.Read -> {
                Text(suggestion.passage.label(), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.reading_plan_day, suggestion.dayNumber, suggestion.totalDays),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DoneCard(log: ReadingLog) {
    InfoCard(highlighted = true) {
        Text(stringResource(R.string.reading_done_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.reading_done_detail, log.passage, log.minutes), style = MaterialTheme.typography.bodyLarge)
        log.note?.let { Text("“$it”", style = MaterialTheme.typography.bodyLarge) }
    }
}

@Composable
private fun ReadingForm(
    state: ReadingUiState,
    onPassageChange: (String) -> Unit,
    onMinutesChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onToggleTimer: () -> Unit,
    onMarkAsRead: () -> Unit,
) {
    OutlinedTextField(
        value = state.passage,
        onValueChange = onPassageChange,
        label = { Text(stringResource(R.string.reading_passage_label)) },
        singleLine = true,
        isError = state.error == ReadingError.PASSAGE_REQUIRED,
        supportingText = if (state.error == ReadingError.PASSAGE_REQUIRED) {
            { Text(stringResource(R.string.reading_error_passage)) }
        } else null,
        modifier = Modifier.fillMaxWidth(),
    )

    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(formatElapsed(state.elapsedSeconds), style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
            FilledTonalButton(onClick = onToggleTimer) {
                Text(stringResource(if (state.timerRunning) R.string.reading_timer_pause else R.string.reading_timer_start))
            }
        }
        Text(
            stringResource(R.string.reading_minimum_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    OutlinedTextField(
        value = state.minutes,
        onValueChange = onMinutesChange,
        label = { Text(stringResource(R.string.reading_minutes_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        isError = state.error == ReadingError.MINUTES_INVALID,
        supportingText = if (state.error == ReadingError.MINUTES_INVALID) {
            { Text(stringResource(R.string.reading_error_minutes)) }
        } else null,
        modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
        value = state.note,
        onValueChange = onNoteChange,
        label = { Text(stringResource(R.string.reading_note_label)) },
        supportingText = { Text(stringResource(R.string.reading_note_hint)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )

    Button(
        onClick = onMarkAsRead,
        enabled = !state.saving,
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) {
        Text(stringResource(R.string.reading_mark_read))
    }
}

private fun formatElapsed(seconds: Long): String = "%02d:%02d".format(seconds / 60, seconds % 60)

@Preview(showBackground = true)
@Composable
private fun ReadingScreenPreview() {
    PanopliaTheme(darkTheme = false) {
        ReadingScreen(
            state = ReadingUiState(loading = false, passage = "Juan 3", minutes = "6", elapsedSeconds = 345),
            onPassageChange = {}, onMinutesChange = {}, onNoteChange = {}, onToggleTimer = {}, onMarkAsRead = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ReadingDonePreview() {
    PanopliaTheme(darkTheme = false) {
        ReadingScreen(
            state = ReadingUiState(loading = false, todayLog = ReadingLog(date = LocalDate.of(2026, 12, 20), passage = "Juan 3", minutes = 8, note = "Dios amó al mundo")),
            onPassageChange = {}, onMinutesChange = {}, onNoteChange = {}, onToggleTimer = {}, onMarkAsRead = {},
        )
    }
}
