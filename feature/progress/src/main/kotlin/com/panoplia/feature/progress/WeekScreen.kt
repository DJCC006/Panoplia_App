package com.panoplia.feature.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import android.content.Context
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.BlockTargetKind
import com.panoplia.core.model.ServiceKind
import com.panoplia.core.model.WeeklyEntry
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.component.formatDate
import com.panoplia.core.ui.theme.PanopliaTheme
import java.time.LocalDate
import java.time.format.FormatStyle

const val WEEK_ROUTE = "progress/week"

fun NavGraphBuilder.weekScreen(onBack: () -> Unit) {
    composable(WEEK_ROUTE) { WeekRoute(onBack) }
}

@Composable
fun WeekRoute(onBack: () -> Unit, viewModel: WeekViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    WeekScreen(
        state = state,
        onSelectKind = viewModel::selectServiceKind,
        onNoteChange = viewModel::onServiceNoteChange,
        onSaveService = viewModel::saveService,
        onReflectionChange = viewModel::onReflectionChange,
        onSaveReflection = viewModel::saveReflection,
        onPlanTarget = viewModel::changePlanTarget,
        onTogglePlanned = viewModel::togglePlannedVerse,
        onSavePlan = viewModel::savePlan,
        onBack = onBack,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WeekScreen(
    state: WeekUiState,
    onSelectKind: (ServiceKind) -> Unit,
    onNoteChange: (String) -> Unit,
    onSaveService: () -> Unit,
    onReflectionChange: (String) -> Unit,
    onSaveReflection: () -> Unit,
    onPlanTarget: (Int) -> Unit,
    onTogglePlanned: (Long) -> Unit,
    onSavePlan: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val week = state.weekStart
    if (state.loading || week == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val saved = state.saved ?: WeeklyEntry(week)
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader(
            title = stringResource(R.string.week_title),
            subtitle = stringResource(R.string.week_range, formatDate(week, FormatStyle.MEDIUM), formatDate(week.plusDays(6), FormatStyle.MEDIUM)),
        )

        SummaryCard(state)

        InfoCard(highlighted = saved.serviceDone) {
            Text(stringResource(R.string.week_service_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.week_service_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ServiceKind.entries.forEach { kind ->
                    FilterChip(
                        selected = state.serviceKind == kind,
                        onClick = { onSelectKind(kind) },
                        label = { Text(stringResource(kindLabel(kind))) },
                    )
                }
            }
            OutlinedTextField(
                value = state.serviceNote,
                onValueChange = onNoteChange,
                label = { Text(stringResource(R.string.week_service_note)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = onSaveService,
                enabled = !state.saving && state.serviceKind != null && (state.serviceDirty || !saved.serviceDone),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(if (saved.serviceDone) R.string.week_service_update else R.string.week_service_save))
            }
            saved.serviceDoneOn?.let {
                Text(stringResource(R.string.week_service_done, formatDate(it, FormatStyle.MEDIUM)), style = MaterialTheme.typography.bodySmall)
            }
        }

        InfoCard(highlighted = saved.reflectionDone) {
            Text(stringResource(R.string.week_reflection_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(prompts[state.promptIndex % prompts.size]), style = MaterialTheme.typography.bodyLarge)
            OutlinedTextField(
                value = state.reflection,
                onValueChange = onReflectionChange,
                label = { Text(stringResource(R.string.week_reflection_label)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = onSaveReflection,
                enabled = !state.saving && state.reflection.isNotBlank() && state.reflectionDirty,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(if (saved.reflectionDone) R.string.week_reflection_update else R.string.week_reflection_save))
            }
            if (saved.reflectionDone) {
                Text(stringResource(R.string.week_reflection_done), style = MaterialTheme.typography.bodySmall)
            }
        }

        AttemptsCard(state)

        PlanCard(state.plan, onPlanTarget, onTogglePlanned, onSavePlan)

        Text(stringResource(R.string.week_footer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.week_action_back)) }
    }
}

/** Resumen de la semana: versículos contra la meta, retención y piezas (sección 7). */
@Composable
private fun SummaryCard(state: WeekUiState) {
    InfoCard {
        Text(stringResource(R.string.week_summary_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.week_goal, state.learned, state.target), style = MaterialTheme.typography.bodyLarge)
        LinearProgressIndicator(
            progress = { if (state.target == 0) 0f else (state.learned.toFloat() / state.target).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            trackColor = MaterialTheme.colorScheme.surface,
            drawStopIndicator = {},
        )
        val percent = state.retention.percent
        Text(
            if (percent == null) {
                stringResource(R.string.week_retention_none)
            } else {
                stringResource(R.string.week_retention, percent, state.retention.successful, state.retention.total)
            },
            style = MaterialTheme.typography.bodyLarge,
        )
        val strongest = state.strongest
        val weakest = state.weakest
        if (strongest == null) {
            Text(stringResource(R.string.week_pieces_none), style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(stringResource(R.string.week_piece_strongest, stringResource(pieceName(strongest.id)), strongest.weekXp), style = MaterialTheme.typography.bodyMedium)
        }
        weakest?.let {
            Text(stringResource(R.string.week_piece_weakest, stringResource(pieceName(it.id)), it.weekXp), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(pieceTip(it.id)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Último paso de la revisión: meta y versículos de la próxima semana. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanCard(plan: NextWeekPlan, onTarget: (Int) -> Unit, onToggle: (Long) -> Unit, onSave: () -> Unit) {
    val next = plan.weekStart ?: return
    InfoCard(highlighted = plan.saved && !plan.dirty) {
        Text(stringResource(R.string.week_plan_title), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.week_range, formatDate(next, FormatStyle.MEDIUM), formatDate(next.plusDays(6), FormatStyle.MEDIUM)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.week_plan_goal), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            OutlinedIconButton(onClick = { onTarget(-1) }, enabled = plan.target > plan.minTarget) {
                Text("−", style = MaterialTheme.typography.titleMedium)
            }
            Text(plan.target.toString(), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp))
            OutlinedIconButton(onClick = { onTarget(1) }, enabled = plan.target < plan.maxTarget) {
                Text("+", style = MaterialTheme.typography.titleMedium)
            }
        }
        if (plan.candidates.isEmpty()) {
            Text(stringResource(R.string.week_plan_no_verses), style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(stringResource(R.string.week_plan_choose, plan.selected.size, plan.target), style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                plan.candidates.forEach { verse ->
                    val chosen = verse.verseId in plan.selected
                    FilterChip(
                        selected = chosen,
                        onClick = { onToggle(verse.verseId) },
                        enabled = chosen || plan.selected.size < plan.target,
                        label = { Text(verse.reference) },
                    )
                }
            }
        }
        Button(onClick = onSave, enabled = plan.dirty, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (plan.saved) R.string.week_plan_update else R.string.week_plan_save))
        }
        if (plan.saved && !plan.dirty) {
            Text(stringResource(R.string.week_plan_done), style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun pieceName(id: ArmorPieceId): Int = when (id) {
    ArmorPieceId.BELT_OF_TRUTH -> R.string.week_piece_belt
    ArmorPieceId.BREASTPLATE_OF_RIGHTEOUSNESS -> R.string.week_piece_breastplate
    ArmorPieceId.GOSPEL_OF_PEACE -> R.string.week_piece_shoes
    ArmorPieceId.SHIELD_OF_FAITH -> R.string.week_piece_shield
    ArmorPieceId.HELMET_OF_SALVATION -> R.string.week_piece_helmet
    ArmorPieceId.SWORD_OF_THE_SPIRIT -> R.string.week_piece_sword
    else -> R.string.week_piece_prayer // ArmorPieceId.PRAYER
}

/** Qué hacer la próxima semana para fortalecer la pieza más débil. */
private fun pieceTip(id: ArmorPieceId): Int = when (id) {
    ArmorPieceId.BELT_OF_TRUTH -> R.string.week_tip_belt
    ArmorPieceId.BREASTPLATE_OF_RIGHTEOUSNESS -> R.string.week_tip_breastplate
    ArmorPieceId.GOSPEL_OF_PEACE -> R.string.week_tip_shoes
    ArmorPieceId.SHIELD_OF_FAITH -> R.string.week_tip_shield
    ArmorPieceId.HELMET_OF_SALVATION -> R.string.week_tip_helmet
    ArmorPieceId.SWORD_OF_THE_SPIRIT -> R.string.week_tip_sword
    else -> R.string.week_tip_prayer // ArmorPieceId.PRAYER
}

/** Intentos de abrir apps o sitios bloqueados (sección 8.5). Los datos no salen del teléfono. */
@Composable
private fun AttemptsCard(state: WeekUiState) {
    val context = LocalContext.current
    InfoCard {
        Text(stringResource(R.string.week_attempts_title), style = MaterialTheme.typography.titleMedium)
        if (state.attempts.isEmpty()) {
            Text(stringResource(R.string.week_attempts_none), style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(pluralStringResource(R.plurals.week_attempts_total, state.totalAttempts, state.totalAttempts), style = MaterialTheme.typography.bodyMedium)
            state.attempts.take(ATTEMPTS_SHOWN).forEach { attempt ->
                val name = remember(attempt.target) { if (attempt.kind == BlockTargetKind.APP) context.appLabel(attempt.target) else attempt.target }
                Row(Modifier.fillMaxWidth()) {
                    Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(attempt.count.toString(), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
        Text(stringResource(R.string.week_attempts_private), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private const val ATTEMPTS_SHOWN = 5

private fun Context.appLabel(packageName: String): String =
    runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString() }.getOrDefault(packageName)

private val prompts = listOf(R.string.week_prompt_1, R.string.week_prompt_2, R.string.week_prompt_3, R.string.week_prompt_4)

private fun kindLabel(kind: ServiceKind): Int = when (kind) {
    ServiceKind.SERVE -> R.string.week_service_serve
    ServiceKind.RECONCILE -> R.string.week_service_reconcile
    ServiceKind.SHARE_VERSE -> R.string.week_service_share
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun WeekPreview() {
    val monday = LocalDate.of(2026, 12, 21)
    PanopliaTheme(darkTheme = false) {
        WeekScreen(
            WeekUiState(
                loading = false, weekStart = monday, learned = 1, target = 2,
                saved = WeeklyEntry(monday, ServiceKind.SERVE, serviceDoneOn = monday.plusDays(1)),
                serviceKind = ServiceKind.SERVE, reflection = "",
            ),
            {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }
}
