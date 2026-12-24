package com.panoplia.feature.memorization.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.panoplia.core.model.Card as VerseCard
import com.panoplia.core.model.CardStage
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseCategory
import com.panoplia.core.model.VerseWithCard
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.theme.PanopliaTheme
import com.panoplia.domain.srs.NewVerseDecision
import com.panoplia.domain.srs.WeeklyGoalStatus
import com.panoplia.feature.memorization.R
import com.panoplia.feature.memorization.common.categoryLabel
import com.panoplia.feature.memorization.common.nextReviewLabel
import com.panoplia.feature.memorization.common.stageLabel
import java.time.LocalDate

@Composable
internal fun LibraryRoute(
    onAddVerse: () -> Unit,
    onEditVerse: (Long) -> Unit,
    onLearn: (Long) -> Unit,
    onReview: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LibraryScreen(state, onAddVerse, onEditVerse, onLearn, onReview)
}

@Composable
internal fun LibraryScreen(
    state: LibraryUiState,
    onAddVerse: () -> Unit,
    onEditVerse: (Long) -> Unit,
    onLearn: (Long) -> Unit,
    onReview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        LibraryUiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is LibraryUiState.Ready -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScreenHeader(title = stringResource(R.string.library_title), modifier = Modifier.weight(1f))
                    Button(onClick = onAddVerse) { Text(stringResource(R.string.library_add)) }
                }
            }
            item { ReviewCard(state.dueCount, onReview) }
            item { WeeklyGoalCard(state.weeklyStatus) }
            if (state.verses.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.library_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            } else {
                item {
                    Text(stringResource(R.string.library_verses_heading), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
                }
                items(state.verses, key = { it.verse.id }) { item ->
                    VerseItem(
                        item = item,
                        today = state.today,
                        planned = item.verse.id in state.planned,
                        canLearn = state.weeklyStatus.decision != NewVerseDecision.TOO_MANY_PENDING_REVIEWS,
                        onClick = { onEditVerse(item.verse.id) },
                        onLearn = { onLearn(item.verse.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewCard(dueCount: Int, onReview: () -> Unit) {
    InfoCard(highlighted = dueCount > 0) {
        Text(
            text = if (dueCount == 0) stringResource(R.string.library_review_none)
            else pluralStringResource(R.plurals.library_review_due, dueCount, dueCount),
            style = MaterialTheme.typography.titleMedium,
        )
        if (dueCount > 0) {
            Button(onClick = onReview, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.library_review_start)) }
        }
    }
}

@Composable
private fun WeeklyGoalCard(status: WeeklyGoalStatus) {
    InfoCard {
        Text(
            stringResource(R.string.weekly_goal_progress, status.learned, status.target),
            style = MaterialTheme.typography.titleMedium,
        )
        LinearProgressIndicator(
            progress = { (status.learned.toFloat() / status.target).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(
                when (status.decision) {
                    NewVerseDecision.ALLOWED -> R.string.weekly_goal_allowed
                    NewVerseDecision.WEEKLY_GOAL_REACHED -> R.string.weekly_goal_reached
                    NewVerseDecision.TOO_MANY_PENDING_REVIEWS -> R.string.weekly_goal_paused
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun VerseItem(
    item: VerseWithCard,
    today: LocalDate,
    planned: Boolean,
    canLearn: Boolean,
    onClick: () -> Unit,
    onLearn: () -> Unit,
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.verse.reference, style = MaterialTheme.typography.titleMedium)
            Text(
                item.verse.text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val details = listOfNotNull(
                categoryLabel(item.verse.category),
                stageLabel(item.card.stage),
                nextReviewLabel(item.card, today),
            ).joinToString(" · ")
            Text(details, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (planned && (item.card.stage == CardStage.NEW || item.card.stage == CardStage.LEARNING)) {
                Text(stringResource(R.string.library_planned), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (item.card.stage == CardStage.NEW || item.card.stage == CardStage.LEARNING) {
                if (canLearn) {
                    FilledTonalButton(onClick = onLearn, modifier = Modifier.padding(top = 4.dp)) {
                        Text(stringResource(if (item.card.stage == CardStage.NEW) R.string.library_learn else R.string.library_continue_learning))
                    }
                } else {
                    OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.padding(top = 4.dp)) {
                        Text(stringResource(R.string.library_learn_paused))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LibraryPreview() {
    val today = LocalDate.of(2026, 12, 20)
    PanopliaTheme(darkTheme = false) {
        LibraryScreen(
            state = LibraryUiState.Ready(
                today = today,
                verses = listOf(
                    VerseWithCard(Verse(1, "Filipenses 4:13", "Todo lo puedo en Cristo que me fortalece.", "RVR1960", VerseCategory.IDENTITY), VerseCard(1, 1, CardStage.REVIEW, today)),
                    VerseWithCard(Verse(2, "Josué 1:9", "Mira que te mando que te esfuerces y seas valiente…", "RVR1960", VerseCategory.PROMISE), VerseCard(2, 2)),
                ),
                weeklyStatus = WeeklyGoalStatus(target = 2, learned = 1, pendingReviews = 1, decision = NewVerseDecision.ALLOWED),
            ),
            onAddVerse = {}, onEditVerse = {}, onLearn = {}, onReview = {},
        )
    }
}
