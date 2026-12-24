package com.panoplia.feature.armor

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.event.ProgressEvent
import com.panoplia.core.ui.component.IconBadge
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.RankMedallion
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.component.SectionHeader
import com.panoplia.core.ui.component.XpProgressBar
import com.panoplia.core.ui.component.formatDate
import com.panoplia.core.ui.component.rememberAppLocale
import com.panoplia.core.ui.icon.ArmorPieceIcons
import com.panoplia.core.ui.theme.PanopliaSpacing
import com.panoplia.core.ui.theme.PanopliaTheme
import com.panoplia.core.ui.theme.PanopliaVisualStyle
import com.panoplia.domain.progression.ArmorPieces
import com.panoplia.domain.progression.ArmorStatus
import com.panoplia.domain.progression.LevelCurve
import com.panoplia.domain.progression.PieceStatus
import com.panoplia.domain.progression.Rank
import com.panoplia.domain.progression.XpAward
import com.panoplia.domain.progression.XpCalculator
import java.time.LocalDate
import java.time.format.FormatStyle

const val ARMOR_ROUTE = "armor"

fun NavGraphBuilder.armorScreen() {
    composable(ARMOR_ROUTE) { ArmorRoute() }
}

@Composable
fun ArmorRoute(modifier: Modifier = Modifier, viewModel: ArmorViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ArmorScreen(state, modifier)
}

@Composable
fun ArmorScreen(state: ArmorUiState, modifier: Modifier = Modifier) {
    when (state) {
        ArmorUiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is ArmorUiState.Ready -> ArmorContent(state, modifier)
    }
}

@Composable
private fun ArmorContent(state: ArmorUiState.Ready, modifier: Modifier = Modifier) {
    val status = state.status
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = PanopliaSpacing.ScreenHorizontal, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(PanopliaSpacing.BetweenCards),
    ) {
        item { ScreenHeader(title = stringResource(R.string.armor_title), subtitle = stringResource(R.string.armor_subtitle)) }
        item { RankCard(status) }
        item { SectionHeader(stringResource(R.string.armor_pieces_heading), Modifier.padding(top = 12.dp)) }
        items(status.pieces, key = { it.id.value }) { PieceCard(it) }
        item { SectionHeader(stringResource(R.string.armor_history_heading), Modifier.padding(top = 12.dp)) }
        if (status.history.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.armor_history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            item { HistoryCard(status.history) }
        }
    }
}

@Composable
private fun RankCard(status: ArmorStatus) {
    val rankDescription = stringResource(R.string.armor_rank_description, status.rank.name)
    InfoCard(highlighted = true) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            RankMedallion(status.rank.name, size = 64.dp, modifier = Modifier.semantics { contentDescription = rankDescription })
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.armor_rank_label, status.rank.name), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.armor_average_level, String.format(rememberAppLocale(), "%.1f", status.averageLevel)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(stringResource(R.string.armor_total_xp, status.totalXp, status.todayXp), style = MaterialTheme.typography.bodyMedium)
                nextRank(status.rank)?.let { next ->
                    Text(
                        stringResource(R.string.armor_next_rank, next.name, next.minAverageLevel),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        XpProgressBar(progress = status.rankProgress, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
    }
}

private fun nextRank(rank: Rank): Rank? = Rank.entries.getOrNull(rank.ordinal + 1)

@Composable
private fun PieceCard(piece: PieceStatus) {
    val labels = pieceLabels(piece.id)
    val progress = piece.progress
    InfoCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(pieceIcon(piece.id), size = 36.dp)
            Column(Modifier.weight(1f)) {
                Text(labels?.let { stringResource(it.name) } ?: piece.id.value, style = MaterialTheme.typography.titleMedium)
                labels?.let { Text(stringResource(it.passage), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Text(stringResource(R.string.armor_level, progress.level), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        XpProgressBar(progress = progress.fraction, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        Text(
            stringResource(R.string.armor_level_progress, progress.xpIntoLevel, progress.xpForNextLevel),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (piece.totalXp == 0 && labels != null) {
            Text(stringResource(labels.howToEarn), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HistoryCard(history: List<XpAward>) {
    InfoCard {
        history.forEachIndexed { index, award ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            HistoryRow(award)
        }
    }
}

@Composable
private fun HistoryRow(award: XpAward) {
    val piece = pieceLabels(award.piece)?.let { stringResource(it.name) } ?: award.piece.value
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(sourceLabel(award.source)), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.armor_history_detail, formatDate(award.date, FormatStyle.MEDIUM), piece),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(stringResource(R.string.armor_xp_gain, award.amount), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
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

private fun previewStatus(): ArmorStatus {
    val day = LocalDate.of(2026, 12, 22)
    val events = listOf(
        ProgressEvent.ReadingCompleted(day.minusDays(1), 10, true),
        ProgressEvent.VerseMastered(day, 1, ArmorPieceId.SHIELD_OF_FAITH),
        ProgressEvent.PrayerLogged(day, 15),
    )
    val awards = XpCalculator().awards(events)
    val curve = LevelCurve()
    val pieces = ArmorPieces.ALL.map { id -> awards.filter { it.piece == id }.sumOf { it.amount }.let { PieceStatus(id, it, curve.progressFor(it)) } }
    val average = pieces.map { it.progress.level }.average()
    return ArmorStatus(pieces, Rank.forAverageLevel(average), average, awards.sumOf { it.amount }, 130, awards.takeLast(ArmorStatus.HISTORY_SIZE).asReversed())
}

@Preview(name = "Armadura", showBackground = true, heightDp = 1400)
@Composable
private fun ArmorPreview() {
    PanopliaTheme(darkTheme = false) { ArmorScreen(ArmorUiState.Ready(previewStatus())) }
}

@Preview(name = "Armadura (Solo Leveling)", showBackground = true, heightDp = 1400)
@Composable
private fun ArmorSoloLevelingPreview() {
    PanopliaTheme(style = PanopliaVisualStyle.SOLO_LEVELING) { ArmorScreen(ArmorUiState.Ready(previewStatus())) }
}
