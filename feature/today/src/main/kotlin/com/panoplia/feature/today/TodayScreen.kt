package com.panoplia.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.domain.srs.NewVerseDecision
import com.panoplia.core.ui.component.MissionCard
import com.panoplia.core.ui.component.PrimaryButton
import com.panoplia.core.ui.component.RingedAvatar
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.component.SectionHeader
import com.panoplia.core.ui.component.StatPill
import com.panoplia.core.ui.component.TagChip
import com.panoplia.core.ui.component.formatDate
import com.panoplia.core.ui.component.rememberAppLocale
import com.panoplia.core.ui.icon.ArmorPieceIcons
import com.panoplia.core.ui.icon.PanopliaIcons
import com.panoplia.core.ui.theme.PanopliaSpacing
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
    val next = state.nextAction

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PanopliaSpacing.ScreenHorizontal, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(PanopliaSpacing.BetweenCards),
    ) {
        ScreenHeader(
            title = stringResource(R.string.today_title),
            subtitle = formatDate(summary.date, FormatStyle.FULL).replaceFirstChar { it.uppercase() },
            accentSubtitle = true,
        )

        HeroSection(summary, onOpenArmor)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(PanopliaIcons.Streak, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = stringResource(R.string.today_streak_at_risk),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        SectionHeader(stringResource(R.string.today_missions_heading), Modifier.padding(top = 12.dp))

        MissionCard(
            title = stringResource(R.string.today_mission_read),
            detail = summary.readingPassage
                ?.let { stringResource(R.string.today_mission_read_done, it) }
                ?: stringResource(R.string.today_mission_read_pending),
            done = summary.readingDone,
            stateDescription = if (summary.readingDone) doneLabel else pendingLabel,
            onClick = onOpenReading,
            active = next == TodayAction.READ,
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
            active = next == TodayAction.REVIEW,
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
            active = next == TodayAction.PRAY,
        )

        if (state.offerNewVerse) {
            MissionCard(
                title = stringResource(R.string.today_mission_new_verse),
                detail = stringResource(R.string.today_mission_new_verse_detail, summary.weeklyLearned, summary.weeklyTarget),
                done = false,
                stateDescription = stringResource(R.string.today_state_optional),
                onClick = onLearnNew,
                active = next == TodayAction.LEARN_NEW,
            )
        } else if (summary.newVerseDecision == NewVerseDecision.TOO_MANY_PENDING_REVIEWS) {
            Text(
                text = stringResource(R.string.today_new_verse_paused),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        PrimaryButton(
            text = stringResource(if (next == null) R.string.today_all_done else R.string.today_start_session),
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
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )

        val closing = summary.closing
        if (closing.total > 0) {
            SectionHeader(stringResource(R.string.today_closing_heading), Modifier.padding(top = 12.dp))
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

        SectionHeader(stringResource(R.string.today_week_heading), Modifier.padding(top = 12.dp))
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
                active = !summary.nextWeekPlanned,
            )
        }
    }
}

/** Retrato con el anillo de avance de rango y la cuadrícula de niveles de las piezas; abre Armadura. */
@Composable
private fun HeroSection(summary: TodaySummary, onOpenArmor: () -> Unit) {
    val level = String.format(rememberAppLocale(), "%.1f", summary.averageLevel)
    val description = stringResource(R.string.today_armor_rank, summary.rank.name, level) + ". " +
        stringResource(R.string.today_armor_xp, summary.todayXp)
    Surface(
        onClick = onOpenArmor,
        color = Color.Transparent,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = description
            },
    ) {
        // Dos mitades iguales, cada una centrada: el bloque queda simétrico y dentro de los márgenes.
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RingedAvatar(progress = summary.rankProgress, size = 120.dp)
                TagChip(text = stringResource(R.string.today_rank_chip, summary.rank.name, level))
                Text(
                    text = stringResource(R.string.today_armor_xp, summary.todayXp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.today_stats_heading),
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Columnas: piezas 1, 3, 5, 7 a la izquierda y 2, 4, 6 a la derecha.
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    listOf(0, 1).forEach { column ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            summary.pieceLevels.filterIndexed { i, _ -> i % 2 == column }.forEach { PieceStat(it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PieceStat(piece: PieceLevel, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(pieceIcon(piece.id), contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
        Text(
            text = stringResource(R.string.today_piece_level, piece.level),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

private fun pieceIcon(id: ArmorPieceId): ImageVector = when (id) {
    ArmorPieceId.BELT_OF_TRUTH -> ArmorPieceIcons.Belt
    ArmorPieceId.BREASTPLATE_OF_RIGHTEOUSNESS -> ArmorPieceIcons.Breastplate
    ArmorPieceId.GOSPEL_OF_PEACE -> ArmorPieceIcons.Shoes
    ArmorPieceId.SHIELD_OF_FAITH -> ArmorPieceIcons.Shield
    ArmorPieceId.HELMET_OF_SALVATION -> ArmorPieceIcons.Helmet
    ArmorPieceId.SWORD_OF_THE_SPIRIT -> ArmorPieceIcons.Sword
    else -> ArmorPieceIcons.Prayer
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
