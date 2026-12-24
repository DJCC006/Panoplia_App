package com.panoplia.feature.liferules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.panoplia.core.model.LifeRule
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.component.formatDate
import com.panoplia.core.ui.theme.PanopliaTheme
import java.time.LocalDate
import java.time.format.FormatStyle
import com.panoplia.core.ui.component.PrimaryButton
import com.panoplia.core.ui.component.SecondaryButton
import com.panoplia.core.ui.theme.PanopliaSpacing
import com.panoplia.core.ui.component.CompletionIndicator
import com.panoplia.core.ui.component.IconBadge
import com.panoplia.core.ui.icon.ArmorPieceIcons

@Composable
fun CheckInRoute(onBack: () -> Unit, onEditRules: () -> Unit, viewModel: CheckInViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CheckInScreen(state, viewModel::toggle, viewModel::save, onEditRules, onBack)
}

@Composable
internal fun CheckInScreen(
    state: CheckInUiState,
    onToggle: (Long) -> Unit,
    onSave: () -> Unit,
    onEditRules: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = PanopliaSpacing.ScreenHorizontal, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(
            title = stringResource(R.string.checkin_title),
            subtitle = state.date?.let { formatDate(it, FormatStyle.FULL).replaceFirstChar { c -> c.uppercase() } },
            accentSubtitle = true,
        )
        if (state.rules.isEmpty()) {
            Text(stringResource(R.string.checkin_no_rules), style = MaterialTheme.typography.bodyLarge)
            PrimaryButton(stringResource(R.string.checkin_write_rules), onClick = onEditRules, modifier = Modifier.fillMaxWidth())
        } else {
            Text(stringResource(R.string.checkin_question), style = MaterialTheme.typography.bodyLarge)
            InfoCard {
                state.rules.forEach { rule ->
                    val checked = state.kept[rule.id] == true
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle(rule.id) }),
                    ) {
                        CompletionIndicator(done = checked, size = 24.dp)
                        Text(rule.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp))
                    }
                }
            }
            Text(
                pluralStringResource(R.plurals.checkin_kept_summary, state.rules.size, state.keptCount, state.rules.size),
                style = MaterialTheme.typography.bodyMedium,
            )
            PrimaryButton(stringResource(if (state.checkedIn) R.string.checkin_update else R.string.checkin_save), onClick = onSave, enabled = !state.saving && (state.dirty || !state.checkedIn), modifier = Modifier.fillMaxWidth())
            if (state.checkedIn && !state.dirty) {
                Text(
                    stringResource(if (state.justSaved) R.string.checkin_saved else R.string.checkin_already_done),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(stringResource(R.string.checkin_no_penalty), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SecondaryButton(stringResource(R.string.checkin_edit_rules), onClick = onEditRules, modifier = Modifier.fillMaxWidth())
        }
        InfoCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBadge(ArmorPieceIcons.Breastplate, size = 36.dp, accent = state.todayXp > 0)
                Text(stringResource(R.string.checkin_day_xp, state.todayXp), style = MaterialTheme.typography.titleMedium)
            }
        }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.liferules_action_back)) }
    }
}

@Preview(showBackground = true)
@Composable
private fun CheckInPreview() {
    PanopliaTheme(darkTheme = false) {
        CheckInScreen(
            CheckInUiState(
                loading = false, date = LocalDate.of(2026, 12, 22),
                rules = listOf(LifeRule(1, "No mentir"), LifeRule(2, "Dormir antes de las 11")),
                kept = mapOf(1L to true), todayXp = 45,
            ),
            {}, {}, {}, {},
        )
    }
}
