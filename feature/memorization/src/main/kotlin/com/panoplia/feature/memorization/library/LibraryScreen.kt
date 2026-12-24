package com.panoplia.feature.memorization.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.panoplia.core.ui.component.CompactPrimaryButton
import com.panoplia.core.ui.component.IconBadge
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.PrimaryButton
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.component.SecondaryButton
import com.panoplia.core.ui.component.SectionHeader
import com.panoplia.core.ui.component.TagChip
import com.panoplia.core.ui.component.XpProgressBar
import com.panoplia.core.ui.icon.PanopliaIcons
import com.panoplia.core.ui.theme.PanopliaSpacing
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
            contentPadding = PaddingValues(horizontal = PanopliaSpacing.ScreenHorizontal, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(PanopliaSpacing.BetweenCards),
        ) {
            item {
                ScreenHeader(
                    title = stringResource(R.string.library_title),
                    actions = {
                        CompactPrimaryButton(text = stringResource(R.string.library_add), onClick = onAddVerse, icon = PanopliaIcons.Add)
                    },
                )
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
                    SectionHeader(stringResource(R.string.library_verses_heading), Modifier.padding(top = 12.dp))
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(if (dueCount > 0) PanopliaIcons.Award else PanopliaIcons.Check, accent = dueCount > 0, size = 36.dp)
            Text(
                text = if (dueCount == 0) stringResource(R.string.library_review_none)
                else pluralStringResource(R.plurals.library_review_due, dueCount, dueCount),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
        }
        if (dueCount > 0) {
            PrimaryButton(
                text = stringResource(R.string.library_review_start),
                onClick = onReview,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun WeeklyGoalCard(status: WeeklyGoalStatus) {
    InfoCard {
        Text(stringResource(R.string.weekly_goal_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            stringResource(R.string.weekly_goal_progress, status.learned, status.target),
            style = MaterialTheme.typography.titleMedium,
        )
        XpProgressBar(
            progress = if (status.target == 0) 1f else status.learned.toFloat() / status.target,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        )
        Text(
            text = stringResource(
                when (status.decision) {
                    NewVerseDecision.ALLOWED -> R.string.weekly_goal_allowed
                    NewVerseDecision.WEEKLY_GOAL_REACHED -> R.string.weekly_goal_reached
                    NewVerseDecision.TOO_MANY_PENDING_REVIEWS -> R.string.weekly_goal_paused
                },
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerseItem(
    item: VerseWithCard,
    today: LocalDate,
    planned: Boolean,
    canLearn: Boolean,
    onClick: () -> Unit,
    onLearn: () -> Unit,
) {
    val learning = item.card.stage == CardStage.NEW || item.card.stage == CardStage.LEARNING
    InfoCard(onClick = onClick, highlighted = planned && learning) {
        Text(item.verse.reference, style = MaterialTheme.typography.titleMedium)
        Text(
            item.verse.text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            TagChip(categoryLabel(item.verse.category), icon = PanopliaIcons.Tag)
            TagChip(stageLabel(item.card.stage), icon = PanopliaIcons.Review, accent = item.card.stage != CardStage.NEW)
            nextReviewLabel(item.card, today)?.let { TagChip(it, icon = PanopliaIcons.Calendar) }
            if (planned && learning) TagChip(stringResource(R.string.library_planned), icon = PanopliaIcons.MemorizeSelected)
        }
        if (learning) {
            if (canLearn) {
                SecondaryButton(
                    text = stringResource(if (item.card.stage == CardStage.NEW) R.string.library_learn else R.string.library_continue_learning),
                    onClick = onLearn,
                    modifier = Modifier.padding(top = 4.dp),
                )
            } else {
                SecondaryButton(
                    text = stringResource(R.string.library_learn_paused),
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.padding(top = 4.dp),
                )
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
