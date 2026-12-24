package com.panoplia.feature.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.panoplia.core.model.ReadingLog
import com.panoplia.core.ui.component.CompletionIndicator
import com.panoplia.core.ui.component.IconBadge
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.PanopliaTextField
import com.panoplia.core.ui.component.PrimaryButton
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.component.TimerCard
import com.panoplia.core.ui.icon.PanopliaIcons
import com.panoplia.core.ui.theme.PanopliaSpacing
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
            .padding(horizontal = PanopliaSpacing.ScreenHorizontal, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(PanopliaSpacing.BetweenCards),
    ) {
        ScreenHeader(title = stringResource(R.string.reading_title), subtitle = stringResource(R.string.reading_subtitle))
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.reading_plan_label), style = MaterialTheme.typography.titleMedium)
                when (suggestion) {
                    PlanSuggestion.Free -> PlanDetail(stringResource(R.string.reading_plan_free))
                    PlanSuggestion.Completed -> PlanDetail(stringResource(R.string.reading_plan_completed))
                    is PlanSuggestion.Read -> {
                        Text(suggestion.passage.label(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        PlanDetail(stringResource(R.string.reading_plan_day, suggestion.dayNumber, suggestion.totalDays))
                    }
                }
            }
            IconBadge(PanopliaIcons.Book)
        }
    }
}

@Composable
private fun PlanDetail(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun DoneCard(log: ReadingLog) {
    InfoCard(highlighted = true) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CompletionIndicator(done = true, size = 28.dp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.reading_done_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.reading_done_detail, log.passage, log.minutes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        log.note?.let {
            Text("“$it”", style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic, modifier = Modifier.padding(top = 4.dp))
        }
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
    PanopliaTextField(
        value = state.passage,
        onValueChange = onPassageChange,
        label = stringResource(R.string.reading_passage_label),
        isError = state.error == ReadingError.PASSAGE_REQUIRED,
        supportingText = if (state.error == ReadingError.PASSAGE_REQUIRED) stringResource(R.string.reading_error_passage) else null,
        modifier = Modifier.fillMaxWidth(),
    )

    TimerCard(
        elapsedSeconds = state.elapsedSeconds,
        running = state.timerRunning,
        hint = if (state.requiredMinutes > 0) {
            pluralStringResource(R.plurals.reading_lock_hint, state.requiredMinutes, state.requiredMinutes)
        } else {
            stringResource(R.string.reading_minimum_hint)
        },
        onToggle = onToggleTimer,
    )
    if (state.error == ReadingError.TIMER_REQUIRED) {
        Text(stringResource(R.string.reading_error_timer), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
    }

    PanopliaTextField(
        value = state.minutes,
        onValueChange = onMinutesChange,
        label = stringResource(R.string.reading_minutes_label),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        isError = state.error == ReadingError.MINUTES_INVALID,
        supportingText = if (state.error == ReadingError.MINUTES_INVALID) stringResource(R.string.reading_error_minutes) else null,
        modifier = Modifier.fillMaxWidth(),
    )

    PanopliaTextField(
        value = state.note,
        onValueChange = onNoteChange,
        label = stringResource(R.string.reading_note_label),
        placeholder = stringResource(R.string.reading_note_hint),
        modifier = Modifier.fillMaxWidth(),
    )

    PrimaryButton(
        text = stringResource(R.string.reading_mark_read),
        onClick = onMarkAsRead,
        enabled = !state.saving,
        icon = PanopliaIcons.Check,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    )
}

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
