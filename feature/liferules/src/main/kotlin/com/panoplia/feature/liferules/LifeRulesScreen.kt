package com.panoplia.feature.liferules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.panoplia.core.model.LifeRule
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.theme.PanopliaTheme
import com.panoplia.core.ui.component.PrimaryButton
import com.panoplia.core.ui.component.PanopliaTextField
import com.panoplia.core.ui.theme.PanopliaSpacing
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import com.panoplia.core.ui.icon.PanopliaIcons

@Composable
fun LifeRulesRoute(onBack: () -> Unit, viewModel: LifeRulesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifeRulesScreen(
        state = state,
        onNewTextChange = viewModel::onNewTextChange,
        onAdd = viewModel::add,
        onStartEditing = viewModel::startEditing,
        onEditingTextChange = viewModel::onEditingTextChange,
        onSaveEditing = viewModel::saveEditing,
        onCancelEditing = viewModel::cancelEditing,
        onRemove = viewModel::remove,
        onBack = onBack,
    )
}

@Composable
internal fun LifeRulesScreen(
    state: LifeRulesUiState,
    onNewTextChange: (String) -> Unit,
    onAdd: () -> Unit,
    onStartEditing: (LifeRule) -> Unit,
    onEditingTextChange: (String) -> Unit,
    onSaveEditing: () -> Unit,
    onCancelEditing: () -> Unit,
    onRemove: (Long) -> Unit,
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
        ScreenHeader(title = stringResource(R.string.liferules_title), subtitle = stringResource(R.string.liferules_subtitle))
        Text(stringResource(R.string.liferules_explanation), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (state.rules.isEmpty()) {
            Text(stringResource(R.string.liferules_empty), style = MaterialTheme.typography.bodyMedium)
        }
        state.rules.forEachIndexed { index, rule ->
            InfoCard {
                if (state.editingId == rule.id) {
                    PanopliaTextField(
                        value = state.editingText,
                        onValueChange = onEditingTextChange,
                        label = null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = onCancelEditing) { Text(stringResource(R.string.liferules_action_cancel)) }
                        TextButton(onClick = onSaveEditing, enabled = state.editingText.isNotBlank()) { Text(stringResource(R.string.liferules_action_save)) }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RuleNumber(index + 1)
                        Text(rule.text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { onRemove(rule.id) }) {
                            Text(stringResource(R.string.liferules_action_remove), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { onStartEditing(rule) }) { Text(stringResource(R.string.liferules_action_edit)) }
                    }
                }
            }
        }

        if (state.canAdd) {
            PanopliaTextField(
                value = state.newText,
                onValueChange = onNewTextChange,
                label = stringResource(R.string.liferules_new_label),
                placeholder = stringResource(R.string.liferules_new_placeholder),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            PrimaryButton(stringResource(R.string.liferules_action_add), icon = PanopliaIcons.Add, onClick = onAdd, enabled = state.newText.isNotBlank(), modifier = Modifier.fillMaxWidth())
        } else {
            Text(stringResource(R.string.liferules_limit, LifeRule.MAX_ACTIVE), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.liferules_action_back)) }
    }
}

/** Número de la regla en un círculo con borde dorado. */
@Composable
private fun RuleNumber(number: Int) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = Modifier.size(32.dp),
    ) {
        Box(contentAlignment = Alignment.Center) { Text(number.toString(), style = MaterialTheme.typography.labelLarge) }
    }
}

@Preview(showBackground = true)
@Composable
private fun LifeRulesPreview() {
    PanopliaTheme(darkTheme = false) {
        LifeRulesScreen(
            LifeRulesUiState(loading = false, rules = listOf(LifeRule(1, "No mentir"), LifeRule(2, "Dormir antes de las 11"))),
            {}, {}, {}, {}, {}, {}, {}, {},
        )
    }
}
