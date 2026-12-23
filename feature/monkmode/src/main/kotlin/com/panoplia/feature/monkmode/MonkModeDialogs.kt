package com.panoplia.feature.monkmode

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.SiteRule
import com.panoplia.core.model.extension.InstalledApp
import com.panoplia.core.ui.component.TimeSelectDialog
import com.panoplia.core.ui.component.rememberAppLocale
import java.time.DayOfWeek
import java.time.format.TextStyle

@Composable
internal fun AllowedAppsDialog(apps: List<InstalledApp>?, initial: Set<String>, onConfirm: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    var selected by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.monkmode_allowed_title)) },
        text = {
            AppList(apps) { app ->
                val checked = app.packageName in selected
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .toggleable(checked, role = Role.Checkbox) { selected = if (it) selected + app.packageName else selected - app.packageName }
                        .padding(vertical = 10.dp),
                ) {
                    Checkbox(checked = checked, onCheckedChange = null)
                    Text(app.name, modifier = Modifier.padding(start = 12.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(selected) }) { Text(stringResource(R.string.monkmode_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.monkmode_action_cancel)) } },
    )
}

@Composable
internal fun ChooseAppDialog(apps: List<InstalledApp>?, onChoose: (InstalledApp) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.monkmode_rule_choose_app)) },
        text = {
            AppList(apps) { app ->
                Text(app.name, modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onChoose(app) }.padding(vertical = 14.dp))
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.monkmode_action_cancel)) } },
    )
}

@Composable
private fun AppList(apps: List<InstalledApp>?, row: @Composable (InstalledApp) -> Unit) {
    when {
        apps == null -> Text(stringResource(R.string.monkmode_apps_loading))
        apps.isEmpty() -> Text(stringResource(R.string.monkmode_apps_empty))
        else -> LazyColumn(Modifier.heightIn(max = 420.dp)) { items(apps, key = { it.packageName }) { row(it) } }
    }
}

private enum class RuleTime { START, END }

@Composable
internal fun RuleDialog(rule: BlockRule, viewModel: MonkModeViewModel) {
    var choosing by remember { mutableStateOf<RuleTime?>(null) }
    val locale = rememberAppLocale()
    AlertDialog(
        onDismissRequest = viewModel::closeDraft,
        title = { Text(rule.appName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                TimeRow(stringResource(R.string.monkmode_rule_from), rule.start) { choosing = RuleTime.START }
                TimeRow(stringResource(R.string.monkmode_rule_to), rule.end) { choosing = RuleTime.END }
                if (rule.start > rule.end) Hint(stringResource(R.string.monkmode_rule_overnight))
                if (rule.start == rule.end) Hint(stringResource(R.string.monkmode_rule_all_day))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.entries.forEach { day ->
                        FilterChip(
                            selected = day in rule.days,
                            onClick = { viewModel.toggleDraftDay(day) },
                            label = { Text(day.getDisplayName(TextStyle.SHORT, locale)) },
                        )
                    }
                }
                if (rule.id != 0L) {
                    TextButton(onClick = viewModel::deleteDraft) { Text(stringResource(R.string.monkmode_rule_delete)) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = viewModel::saveDraft, enabled = rule.days.isNotEmpty()) { Text(stringResource(R.string.monkmode_save)) }
        },
        dismissButton = { TextButton(onClick = viewModel::closeDraft) { Text(stringResource(R.string.monkmode_action_cancel)) } },
    )
    when (choosing) {
        RuleTime.START -> TimeSelectDialog(stringResource(R.string.monkmode_rule_from), rule.start, { choosing = null; viewModel.setDraftStart(it) }, { choosing = null })
        RuleTime.END -> TimeSelectDialog(stringResource(R.string.monkmode_rule_to), rule.end, { choosing = null; viewModel.setDraftEnd(it) }, { choosing = null })
        null -> Unit
    }
}

@Composable
internal fun daysSummary(days: Set<DayOfWeek>): String {
    val locale = rememberAppLocale()
    return if (days.size == DayOfWeek.entries.size) {
        stringResource(R.string.monkmode_every_day)
    } else {
        days.sorted().joinToString { it.getDisplayName(TextStyle.SHORT, locale) }
    }
}

@Composable
internal fun SiteDialog(rule: SiteRule, state: MonkModeUiState, viewModel: MonkModeViewModel) {
    var choosing by remember { mutableStateOf<RuleTime?>(null) }
    val locale = rememberAppLocale()
    AlertDialog(
        onDismissRequest = viewModel::closeSiteDraft,
        title = { Text(stringResource(if (rule.id == 0L) R.string.monkmode_site_new else R.string.monkmode_site_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = state.siteInput,
                    onValueChange = viewModel::onSiteInputChange,
                    label = { Text(stringResource(R.string.monkmode_site_domain)) },
                    placeholder = { Text("youtube.com") },
                    singleLine = true,
                    isError = state.invalidSite,
                    supportingText = { Text(stringResource(if (state.invalidSite) R.string.monkmode_site_invalid else R.string.monkmode_site_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                TimeRow(stringResource(R.string.monkmode_rule_from), rule.start) { choosing = RuleTime.START }
                TimeRow(stringResource(R.string.monkmode_rule_to), rule.end) { choosing = RuleTime.END }
                if (rule.start > rule.end) Hint(stringResource(R.string.monkmode_rule_overnight))
                if (rule.start == rule.end) Hint(stringResource(R.string.monkmode_rule_all_day))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.entries.forEach { day ->
                        FilterChip(
                            selected = day in rule.days,
                            onClick = { viewModel.toggleSiteDay(day) },
                            label = { Text(day.getDisplayName(TextStyle.SHORT, locale)) },
                        )
                    }
                }
                if (rule.id != 0L) {
                    TextButton(onClick = viewModel::deleteSite) { Text(stringResource(R.string.monkmode_site_delete)) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = viewModel::saveSite, enabled = rule.days.isNotEmpty() && state.siteInput.isNotBlank()) { Text(stringResource(R.string.monkmode_save)) }
        },
        dismissButton = { TextButton(onClick = viewModel::closeSiteDraft) { Text(stringResource(R.string.monkmode_action_cancel)) } },
    )
    when (choosing) {
        RuleTime.START -> TimeSelectDialog(stringResource(R.string.monkmode_rule_from), rule.start, { choosing = null; viewModel.setSiteStart(it) }, { choosing = null })
        RuleTime.END -> TimeSelectDialog(stringResource(R.string.monkmode_rule_to), rule.end, { choosing = null; viewModel.setSiteEnd(it) }, { choosing = null })
        null -> Unit
    }
}

@Composable
internal fun FocusConfirmDialog(minutes: Int, viewModel: MonkModeViewModel) {
    AlertDialog(
        onDismissRequest = viewModel::cancelStartFocus,
        title = { Text(stringResource(R.string.monkmode_focus_confirm_title, minutes)) },
        text = { Text(stringResource(R.string.monkmode_focus_confirm_body)) },
        confirmButton = { TextButton(onClick = viewModel::startFocus) { Text(stringResource(R.string.monkmode_focus_confirm)) } },
        dismissButton = { TextButton(onClick = viewModel::cancelStartFocus) { Text(stringResource(R.string.monkmode_action_cancel)) } },
    )
}
