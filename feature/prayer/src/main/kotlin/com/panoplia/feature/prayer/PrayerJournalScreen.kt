package com.panoplia.feature.prayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.panoplia.core.model.GratitudeEntry
import com.panoplia.core.model.PrayerLog
import com.panoplia.core.model.PrayerRequest
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.component.formatDate
import com.panoplia.core.ui.theme.PanopliaTheme
import java.time.LocalDate
import java.time.format.FormatStyle
import com.panoplia.core.ui.component.PrimaryButton
import com.panoplia.core.ui.component.PanopliaTextField
import com.panoplia.core.ui.theme.PanopliaSpacing

@Composable
fun PrayerJournalRoute(onBack: () -> Unit, viewModel: PrayerJournalViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PrayerJournalScreen(
        state = state,
        actions = JournalActions(
            onSelectTab = viewModel::selectTab,
            onNewRequestChange = viewModel::onNewRequestChange,
            onAddRequest = viewModel::addRequest,
            onStartAnswering = viewModel::startAnswering,
            onAnswerNoteChange = viewModel::onAnswerNoteChange,
            onConfirmAnswered = viewModel::confirmAnswered,
            onCancelAnswering = viewModel::cancelAnswering,
            onArchiveRequest = viewModel::archiveRequest,
            onNewGratitudeChange = viewModel::onNewGratitudeChange,
            onAddGratitude = viewModel::addGratitude,
            onDeleteGratitude = viewModel::deleteGratitude,
            onBack = onBack,
        ),
    )
}

internal data class JournalActions(
    val onSelectTab: (JournalTab) -> Unit = {},
    val onNewRequestChange: (String) -> Unit = {},
    val onAddRequest: () -> Unit = {},
    val onStartAnswering: (Long) -> Unit = {},
    val onAnswerNoteChange: (String) -> Unit = {},
    val onConfirmAnswered: () -> Unit = {},
    val onCancelAnswering: () -> Unit = {},
    val onArchiveRequest: (Long) -> Unit = {},
    val onNewGratitudeChange: (String) -> Unit = {},
    val onAddGratitude: () -> Unit = {},
    val onDeleteGratitude: (Long) -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
internal fun PrayerJournalScreen(state: PrayerJournalUiState, actions: JournalActions, modifier: Modifier = Modifier) {
    if (state.loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.journal_title),
            subtitle = stringResource(R.string.journal_subtitle),
            modifier = Modifier.padding(start = PanopliaSpacing.ScreenHorizontal, end = PanopliaSpacing.ScreenHorizontal, top = 24.dp, bottom = 8.dp),
        )
        PrimaryTabRow(
            selectedTabIndex = state.tab.ordinal,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            JournalTab.entries.forEach { tab ->
                Tab(
                    selected = state.tab == tab,
                    onClick = { actions.onSelectTab(tab) },
                    text = { Text(stringResource(tabLabel(tab)), style = MaterialTheme.typography.labelLarge) },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = PanopliaSpacing.ScreenHorizontal, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state.tab) {
                JournalTab.REQUESTS -> requestsTab(state, actions)
                JournalTab.GRATITUDE -> gratitudeTab(state, actions)
                JournalTab.HISTORY -> historyTab(state.history)
            }
            item { TextButton(onClick = actions.onBack, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.prayer_action_back)) } }
        }
    }

    state.answering?.let { request ->
        AlertDialog(
            onDismissRequest = actions.onCancelAnswering,
            title = { Text(stringResource(R.string.journal_answer_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(request.text, style = MaterialTheme.typography.bodyLarge)
                    PanopliaTextField(
                        value = state.answerNote,
                        singleLine = false,
                        onValueChange = actions.onAnswerNoteChange,
                        label = stringResource(R.string.journal_answer_note),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(stringResource(R.string.journal_answer_final), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(onClick = actions.onConfirmAnswered) { Text(stringResource(R.string.journal_answer_confirm)) } },
            dismissButton = { TextButton(onClick = actions.onCancelAnswering) { Text(stringResource(R.string.journal_action_cancel)) } },
        )
    }
}

private fun tabLabel(tab: JournalTab): Int = when (tab) {
    JournalTab.REQUESTS -> R.string.journal_tab_requests
    JournalTab.GRATITUDE -> R.string.journal_tab_gratitude
    JournalTab.HISTORY -> R.string.journal_tab_history
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp).semantics { heading() })
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun LazyListScope.requestsTab(state: PrayerJournalUiState, actions: JournalActions) {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PanopliaTextField(
                value = state.newRequest,
                singleLine = false,
                onValueChange = actions.onNewRequestChange,
                label = stringResource(R.string.journal_new_request),
                modifier = Modifier.fillMaxWidth(),
            )
            PrimaryButton(stringResource(R.string.journal_add_request), onClick = actions.onAddRequest, enabled = state.newRequest.isNotBlank(), modifier = Modifier.fillMaxWidth())
        }
    }
    item { SectionTitle(pluralStringResource(R.plurals.journal_pending_heading, state.pending.size, state.pending.size)) }
    if (state.pending.isEmpty()) item { Hint(stringResource(R.string.journal_pending_empty)) }
    items(state.pending, key = { "p${it.id}" }) { request ->
        InfoCard {
            Text(request.text, style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.journal_since, formatDate(request.createdOn, FormatStyle.MEDIUM)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { actions.onArchiveRequest(request.id) }) {
                    Text(stringResource(R.string.journal_archive), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { actions.onStartAnswering(request.id) }) { Text(stringResource(R.string.journal_mark_answered)) }
            }
        }
    }
    item { SectionTitle(stringResource(R.string.journal_answered_heading)) }
    if (state.answered.isEmpty()) item { Hint(stringResource(R.string.journal_answered_empty)) }
    items(state.answered, key = { "a${it.id}" }) { request ->
        InfoCard(highlighted = true) {
            Text(request.text, style = MaterialTheme.typography.bodyLarge)
            request.answeredOn?.let {
                Text(stringResource(R.string.journal_answered_on, formatDate(it, FormatStyle.MEDIUM)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            request.answerNote?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

private fun LazyListScope.gratitudeTab(state: PrayerJournalUiState, actions: JournalActions) {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PanopliaTextField(
                value = state.newGratitude,
                singleLine = false,
                onValueChange = actions.onNewGratitudeChange,
                label = stringResource(R.string.journal_new_gratitude),
                modifier = Modifier.fillMaxWidth(),
            )
            PrimaryButton(stringResource(R.string.journal_add_gratitude), onClick = actions.onAddGratitude, enabled = state.newGratitude.isNotBlank(), modifier = Modifier.fillMaxWidth())
            Hint(stringResource(R.string.journal_gratitude_hint))
        }
    }
    if (state.gratitude.isEmpty()) item { Hint(stringResource(R.string.journal_gratitude_empty)) }
    items(state.gratitude, key = { it.id }) { entry ->
        InfoCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(entry.text, style = MaterialTheme.typography.bodyLarge)
                    Text(formatDate(entry.date, FormatStyle.MEDIUM), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { actions.onDeleteGratitude(entry.id) }) {
                    Text(stringResource(R.string.journal_delete), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun LazyListScope.historyTab(history: List<PrayerLog>) {
    if (history.isEmpty()) item { Hint(stringResource(R.string.journal_history_empty)) }
    items(history, key = { it.id }) { log ->
        InfoCard {
            Text(
                pluralStringResource(R.plurals.journal_history_item, log.minutes, formatDate(log.date, FormatStyle.MEDIUM), log.minutes),
                style = MaterialTheme.typography.titleMedium,
            )
            log.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun JournalPreview() {
    val day = LocalDate.of(2026, 12, 22)
    PanopliaTheme(darkTheme = false) {
        PrayerJournalScreen(
            PrayerJournalUiState(
                loading = false,
                pending = listOf(PrayerRequest(1, "Por la salud de mi madre", day.minusDays(3))),
                answered = listOf(PrayerRequest(2, "Trabajo nuevo", day.minusDays(20), answeredOn = day, answerNote = "Me llamaron")),
            ),
            JournalActions(),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun JournalGratitudePreview() {
    PanopliaTheme(darkTheme = false) {
        PrayerJournalScreen(
            PrayerJournalUiState(loading = false, tab = JournalTab.GRATITUDE, gratitude = listOf(GratitudeEntry(1, LocalDate.of(2026, 12, 22), "Un día tranquilo"))),
            JournalActions(),
        )
    }
}
