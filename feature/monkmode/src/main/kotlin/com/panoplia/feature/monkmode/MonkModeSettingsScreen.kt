package com.panoplia.feature.monkmode

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.panoplia.core.model.BlockRule
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.component.TimeSelectDialog
import com.panoplia.core.ui.component.formatTime
import com.panoplia.domain.monkmode.ObserveFocusSession
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.LocalTime
import com.panoplia.core.ui.component.SecondaryButton
import com.panoplia.core.ui.theme.PanopliaSpacing
import com.panoplia.core.ui.component.Stepper
import com.panoplia.core.ui.component.ChoiceChip

private enum class Picker { START, DEADLINE, ALLOWED, NEW_RULE }

@Composable
internal fun MonkModeSettingsRoute(onBack: () -> Unit, viewModel: MonkModeViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshService()
        onPauseOrDispose { }
    }
    if (state.status == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = PanopliaSpacing.ScreenHorizontal, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(PanopliaSpacing.BetweenCards),
    ) {
        ScreenHeader(title = stringResource(R.string.monkmode_title), subtitle = stringResource(R.string.monkmode_subtitle))
        if (!state.editable) {
            InfoCard(highlighted = true) { Text(stringResource(R.string.monkmode_read_only)) }
        }
        if (!state.serviceEnabled) ServiceCard()
        MorningCard(state, viewModel, onPick = { picker = it })
        FocusCard(state, viewModel)
        RulesCard(state, viewModel, onAdd = { picker = Picker.NEW_RULE })
        SitesCard(state, viewModel)
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.monkmode_action_back)) }
    }

    val close = { picker = null }
    when (picker) {
        Picker.START -> TimeSelectDialog(stringResource(R.string.monkmode_start), state.config.start, { close(); viewModel.setStart(it) }, close)
        Picker.DEADLINE -> TimeSelectDialog(stringResource(R.string.monkmode_deadline), state.config.deadline, { close(); viewModel.setDeadline(it) }, close)
        Picker.ALLOWED -> AllowedAppsDialog(state.apps, state.config.allowedPackages, { close(); viewModel.setAllowed(it) }, close)
        Picker.NEW_RULE -> ChooseAppDialog(state.apps, { close(); viewModel.newRule(it) }, close)
        null -> Unit
    }
    state.draft?.let { RuleDialog(it, viewModel) }
    state.siteDraft?.let { SiteDialog(it, state, viewModel) }
    if (state.confirmFocus) FocusConfirmDialog(state.focusMinutes, viewModel)
}

/** Sesión de enfoque: bloquea toda la lista durante un tiempo fijo, sin poder cancelarla. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusCard(state: MonkModeUiState, viewModel: MonkModeViewModel) {
    val focus = state.focus
    InfoCard(highlighted = focus != null) {
        Text(stringResource(R.string.monkmode_focus), style = MaterialTheme.typography.titleMedium)
        if (focus != null) {
            val until = LocalDateTime.ofInstant(focus.endsAt, ZoneId.systemDefault()).toLocalTime()
            Text(stringResource(R.string.monkmode_focus_active, formatTime(until)), style = MaterialTheme.typography.bodyLarge)
            Hint(stringResource(R.string.monkmode_focus_active_hint))
        } else {
            Hint(stringResource(R.string.monkmode_focus_description))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ObserveFocusSession.DURATIONS_MINUTES.forEach { minutes ->
                    ChoiceChip(
                        text = stringResource(R.string.monkmode_minutes, minutes),
                        selected = state.focusMinutes == minutes,
                        onClick = { viewModel.selectFocusMinutes(minutes) },
                    )
                }
            }
            val empty = state.rules.isEmpty() && state.siteRules.isEmpty()
            SecondaryButton(stringResource(R.string.monkmode_focus_start), onClick = viewModel::askStartFocus, enabled = !empty)
            if (empty) Hint(stringResource(R.string.monkmode_focus_empty))
        }
    }
}

@Composable
private fun SitesCard(state: MonkModeUiState, viewModel: MonkModeViewModel) {
    InfoCard {
        Text(stringResource(R.string.monkmode_sites), style = MaterialTheme.typography.titleMedium)
        Hint(stringResource(R.string.monkmode_sites_description))
        state.siteRules.forEach { rule ->
            SwitchRow(rule.domain, rule.enabled, state.editable) { viewModel.setSiteEnabled(rule, it) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.monkmode_rule_summary, formatTime(rule.start), formatTime(rule.end), daysSummary(rule.days)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { viewModel.editSite(rule) }, enabled = state.editable) { Text(stringResource(R.string.monkmode_rule_edit)) }
            }
        }
        SecondaryButton(stringResource(R.string.monkmode_site_add), onClick = viewModel::newSite, enabled = state.editable)
        Hint(stringResource(R.string.monkmode_sites_browsers))
    }
}

/** Sin el permiso de accesibilidad no se puede bloquear nada. */
@Composable
private fun ServiceCard() {
    val context = LocalContext.current
    InfoCard {
        Text(stringResource(R.string.monkmode_service_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.monkmode_service_description), style = MaterialTheme.typography.bodyMedium)
        SecondaryButton(stringResource(R.string.monkmode_service_open), onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        Hint(stringResource(R.string.monkmode_service_restricted))
        TextButton(
            onClick = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
            },
        ) { Text(stringResource(R.string.monkmode_service_app_info)) }
    }
}

@Composable
private fun MorningCard(state: MonkModeUiState, viewModel: MonkModeViewModel, onPick: (Picker) -> Unit) {
    val config = state.config
    InfoCard {
        SwitchRow(stringResource(R.string.monkmode_morning), config.enabled, state.editable, viewModel::setEnabled)
        Hint(stringResource(R.string.monkmode_morning_description))
        TimeRow(stringResource(R.string.monkmode_start), config.start, state.editable) { onPick(Picker.START) }
        TimeRow(stringResource(R.string.monkmode_deadline), config.deadline, state.editable) { onPick(Picker.DEADLINE) }
        if (state.invalidWindow) {
            Text(stringResource(R.string.monkmode_invalid_window), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
        }
        MinutesRow(stringResource(R.string.monkmode_min_reading), config.minReadingMinutes, state.editable, viewModel::setMinReading)
        MinutesRow(stringResource(R.string.monkmode_min_prayer), config.minPrayerMinutes, state.editable, viewModel::setMinPrayer)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                pluralStringResource(R.plurals.monkmode_allowed_count, config.allowedPackages.size, config.allowedPackages.size),
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { onPick(Picker.ALLOWED) }, enabled = state.editable) { Text(stringResource(R.string.monkmode_choose)) }
        }
        Hint(stringResource(R.string.monkmode_always_allowed))
    }
}

@Composable
private fun RulesCard(state: MonkModeUiState, viewModel: MonkModeViewModel, onAdd: () -> Unit) {
    InfoCard {
        Text(stringResource(R.string.monkmode_rules), style = MaterialTheme.typography.titleMedium)
        Hint(stringResource(R.string.monkmode_rules_description))
        state.rules.forEach { rule -> RuleRow(rule, state.editable, viewModel) }
        SecondaryButton(stringResource(R.string.monkmode_rule_add), onClick = onAdd, enabled = state.editable)
    }
}

@Composable
private fun RuleRow(rule: BlockRule, editable: Boolean, viewModel: MonkModeViewModel) {
    SwitchRow(rule.appName, rule.enabled, editable) { viewModel.setRuleEnabled(rule, it) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.monkmode_rule_summary, formatTime(rule.start), formatTime(rule.end), daysSummary(rule.days)),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { viewModel.editRule(rule) }, enabled = editable) { Text(stringResource(R.string.monkmode_rule_edit)) }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
internal fun TimeRow(label: String, time: LocalTime, enabled: Boolean = true, onChange: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onChange, enabled = enabled) { Text(formatTime(time), style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun MinutesRow(label: String, minutes: Int, enabled: Boolean, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Stepper(
            value = minutes,
            onDecrease = { onChange(minutes - 1) },
            onIncrease = { onChange(minutes + 1) },
            canDecrease = enabled && minutes > MonkModeViewModel.MINUTES_RANGE.first,
            canIncrease = enabled && minutes < MonkModeViewModel.MINUTES_RANGE.last,
            decreaseDescription = stringResource(R.string.monkmode_minutes_less, label),
            increaseDescription = stringResource(R.string.monkmode_minutes_more, label),
            unit = stringResource(R.string.monkmode_minutes_unit),
        )
    }
}

@Composable
internal fun Hint(text: String) =
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
