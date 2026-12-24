package com.panoplia.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.panoplia.domain.srs.NewVerseDecision
import com.panoplia.core.ui.component.MissionCard
import com.panoplia.core.ui.component.StatPill
import com.panoplia.core.ui.component.formatDate
import com.panoplia.core.ui.component.rememberAppLocale
import com.panoplia.core.ui.theme.PanopliaTheme
import com.panoplia.core.ui.theme.PanopliaVisualStyle
import java.time.LocalDate
import java.time.format.FormatStyle

const val TODAY_ROUTE = "today"

/** :app decide a dónde lleva cada acción; la feature no conoce las otras pantallas. */
fun NavGraphBuilder.todayScreen(
    onOpenReading: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenPrayer: () -> Unit,
    onLearnNew: () -> Unit,
    onOpenArmor: () -> Unit,
    onOpenCheckIn: () -> Unit,
    onOpenWeek: () -> Unit,
) {
    composable(TODAY_ROUTE) {
        TodayRoute(
            onOpenReading = onOpenReading, onOpenReview = onOpenReview, onOpenPrayer = onOpenPrayer,
            onLearnNew = onLearnNew, onOpenArmor = onOpenArmor, onOpenCheckIn = onOpenCheckIn, onOpenWeek = onOpenWeek,
        )
    }
}

@Composable
fun TodayRoute(
    onOpenReading: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenPrayer: () -> Unit,
    onLearnNew: () -> Unit,
    onOpenArmor: () -> Unit,
    onOpenCheckIn: () -> Unit,
    onOpenWeek: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TodayScreen(
        state = state,
        onOpenReading = onOpenReading,
        onOpenReview = onOpenReview,
        onOpenPrayer = onOpenPrayer,
        onLearnNew = onLearnNew,
        onOpenArmor = onOpenArmor,
        onOpenCheckIn = onOpenCheckIn,
        onOpenWeek = onOpenWeek,
        modifier = modifier,
    )
}

@Composable
fun TodayScreen(
    state: TodayUiState,
    onOpenReading: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenPrayer: () -> Unit,
    onLearnNew: () -> Unit,
    onOpenArmor: () -> Unit,
    onOpenCheckIn: () -> Unit,
    onOpenWeek: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        TodayUiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is TodayUiState.Ready -> TodayContent(state, onOpenReading, onOpenReview, onOpenPrayer, onLearnNew, onOpenArmor, onOpenCheckIn, onOpenWeek, modifier)
    }
}

@Composable
private fun TodayContent(
    state: TodayUiState.Ready,
    onOpenReading: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenPrayer: () -> Unit,
    onLearnNew: () -> Unit,
    onOpenArmor: () -> Unit,
    onOpenCheckIn: () -> Unit,
    onOpenWeek: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = state.summary
    val doneLabel = stringResource(R.string.today_state_done)
    val pendingLabel = stringResource(R.string.today_state_pending)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.today_title),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = formatDate(summary.date, FormatStyle.FULL),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ArmorSummaryCard(summary, onOpenArmor)

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatPill(
                value = summary.streakDays.toString(),
                label = pluralStringResource(R.plurals.today_streak_label, summary.streakDays),
                modifier = Modifier.weight(1f),
            )
            StatPill(
                value = "${state.completedMissions}/$MISSIONS",
                label = stringResource(R.string.today_missions_label),
                modifier = Modifier.weight(1f),
            )
            StatPill(
                value = "${summary.weeklyLearned}/${summary.weeklyTarget}",
                label = stringResource(R.string.today_weekly_goal_label),
                modifier = Modifier.weight(1f),
            )
        }

        if (summary.streakAtRisk) {
            Text(
                text = stringResource(R.string.today_streak_at_risk),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Text(
            text = stringResource(R.string.today_missions_heading),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 8.dp).semantics { heading() },
        )

        MissionCard(
            title = stringResource(R.string.today_mission_read),
            detail = summary.readingPassage
                ?.let { stringResource(R.string.today_mission_read_done, it) }
                ?: stringResource(R.string.today_mission_read_pending),
            done = summary.readingDone,
            stateDescription = if (summary.readingDone) doneLabel else pendingLabel,
            onClick = onOpenReading,
        )
        MissionCard(
            title = stringResource(R.string.today_mission_review),
            detail = if (summary.dueReviews == 0) {
                stringResource(R.string.today_mission_review_done)
            } else {
                pluralStringResource(R.plurals.today_mission_review_pending, summary.dueReviews, summary.dueReviews)
            },
            done = summary.dueReviews == 0,
            stateDescription = if (summary.dueReviews == 0) doneLabel else pendingLabel,
            onClick = onOpenReview,
        )
        MissionCard(
            title = stringResource(R.string.today_mission_pray),
            detail = if (summary.prayerMinutes > 0) {
                pluralStringResource(R.plurals.today_mission_pray_done, summary.prayerMinutes, summary.prayerMinutes)
            } else {
                stringResource(R.string.today_mission_pray_pending)
            },
            done = summary.prayerMinutes > 0,
            stateDescription = if (summary.prayerMinutes > 0) doneLabel else pendingLabel,
            onClick = onOpenPrayer,
        )

        if (state.offerNewVerse) {
            MissionCard(
                title = stringResource(R.string.today_mission_new_verse),
                detail = stringResource(R.string.today_mission_new_verse_detail, summary.weeklyLearned, summary.weeklyTarget),
                done = false,
                stateDescription = stringResource(R.string.today_state_optional),
                onClick = onLearnNew,
            )
        } else if (summary.newVerseDecision == NewVerseDecision.TOO_MANY_PENDING_REVIEWS) {
            Text(
                text = stringResource(R.string.today_new_verse_paused),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val closing = summary.closing
        if (closing.total > 0) {
            Text(
                text = stringResource(R.string.today_closing_heading),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 8.dp).semantics { heading() },
            )
            MissionCard(
                title = stringResource(R.string.today_closing_title),
                detail = if (closing.checkedIn) {
                    pluralStringResource(R.plurals.today_closing_done, closing.total, closing.kept, closing.total)
                } else {
                    stringResource(R.string.today_closing_pending)
                },
                done = closing.checkedIn,
                stateDescription = if (closing.checkedIn) doneLabel else pendingLabel,
                onClick = onOpenCheckIn,
            )
        }

        Text(
            text = stringResource(R.string.today_week_heading),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 8.dp).semantics { heading() },
        )
        val weekDone = summary.serviceDone && summary.reflectionDone
        MissionCard(
            title = stringResource(R.string.today_week_title),
            detail = stringResource(
                R.string.today_week_detail,
                stringResource(if (summary.serviceDone) R.string.today_week_done else R.string.today_week_pending),
                stringResource(if (summary.reflectionDone) R.string.today_week_done_f else R.string.today_week_pending),
            ),
            done = weekDone,
            stateDescription = if (weekDone) doneLabel else pendingLabel,
            onClick = onOpenWeek,
        )
        if (summary.reviewDay) {
            MissionCard(
                title = stringResource(R.string.today_review_title),
                detail = stringResource(if (summary.nextWeekPlanned) R.string.today_review_done else R.string.today_review_pending),
                done = summary.nextWeekPlanned,
                stateDescription = if (summary.nextWeekPlanned) doneLabel else pendingLabel,
                onClick = onOpenWeek,
            )
        }

        Spacer(Modifier.height(8.dp))
        val next = state.nextAction
        Button(
            onClick = {
                when (next) {
                    TodayAction.READ -> onOpenReading()
                    TodayAction.REVIEW -> onOpenReview()
                    TodayAction.PRAY -> onOpenPrayer()
                    TodayAction.LEARN_NEW -> onLearnNew()
                    null -> Unit
                }
            },
            enabled = next != null,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(stringResource(if (next == null) R.string.today_all_done else R.string.today_start_session))
        }
    }
}

@Composable
private fun ArmorSummaryCard(summary: TodaySummary, onClick: () -> Unit) {
    val level = String.format(rememberAppLocale(), "%.1f", summary.averageLevel)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(52.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(summary.rank.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.today_armor_rank, summary.rank.name, level), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.today_armor_xp, summary.todayXp), style = MaterialTheme.typography.bodyMedium)
            }
            Text(stringResource(R.string.today_armor_open), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Lectura, repaso y oración. */
private const val MISSIONS = 3

private fun previewState(readingDone: Boolean, due: Int, streak: Int) = TodayUiState.Ready(
    TodaySummary(
        date = LocalDate.of(2026, 12, 20),
        readingDone = readingDone,
        readingPassage = if (readingDone) "Efesios 6:10-18" else null,
        dueReviews = due,
        prayerMinutes = if (readingDone) 10 else 0,
        streakDays = streak,
        streakAtRisk = !readingDone && streak > 0,
    ),
)

@Preview(name = "Hoy - pendiente", showBackground = true)
@Composable
private fun TodayPendingPreview() {
    PanopliaTheme(darkTheme = false) {
        TodayScreen(previewState(readingDone = false, due = 4, streak = 6), {}, {}, {}, {}, {}, {}, {})
    }
}

@Preview(name = "Hoy - completado (Solo Leveling)", showBackground = true)
@Composable
private fun TodayDonePreview() {
    PanopliaTheme(style = PanopliaVisualStyle.SOLO_LEVELING) {
        TodayScreen(previewState(readingDone = true, due = 0, streak = 7), {}, {}, {}, {}, {}, {}, {})
    }
}
