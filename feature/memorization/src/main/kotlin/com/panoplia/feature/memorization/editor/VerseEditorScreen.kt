package com.panoplia.feature.memorization.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.panoplia.core.model.VerseCategory
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.feature.memorization.R
import com.panoplia.feature.memorization.common.categoryLabel

@Composable
internal fun VerseEditorRoute(
    onSaved: (verseId: Long, learnNow: Boolean) -> Unit,
    onDeleted: () -> Unit,
    onBack: () -> Unit,
    viewModel: VerseEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.event) {
        when (val event = state.event) {
            is EditorEvent.Saved -> onSaved(event.verseId, event.learnNow)
            EditorEvent.Deleted -> onDeleted()
            null -> return@LaunchedEffect
        }
        viewModel.onEventHandled()
    }
    VerseEditorScreen(
        state = state,
        onReferenceChange = viewModel::onReferenceChange,
        onTextChange = viewModel::onTextChange,
        onVersionChange = viewModel::onVersionChange,
        onCategoryChange = viewModel::onCategoryChange,
        onSave = viewModel::save,
        onDelete = viewModel::requestDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onCancelDelete = viewModel::cancelDelete,
        onBack = onBack,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VerseEditorScreen(
    state: VerseEditorUiState,
    onReferenceChange: (String) -> Unit,
    onTextChange: (String) -> Unit,
    onVersionChange: (String) -> Unit,
    onCategoryChange: (VerseCategory) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val required = stringResource(R.string.editor_required)
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.memorization_action_back)) }
        ScreenHeader(
            title = stringResource(if (state.isNew) R.string.editor_title_new else R.string.editor_title_edit),
            subtitle = stringResource(R.string.editor_subtitle),
        )
        OutlinedTextField(
            value = state.reference,
            onValueChange = onReferenceChange,
            label = { Text(stringResource(R.string.editor_reference)) },
            placeholder = { Text(stringResource(R.string.editor_reference_placeholder)) },
            singleLine = true,
            isError = EditorField.REFERENCE in state.missingFields,
            supportingText = if (EditorField.REFERENCE in state.missingFields) ({ Text(required) }) else null,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.text,
            onValueChange = onTextChange,
            label = { Text(stringResource(R.string.editor_text)) },
            minLines = 4,
            isError = EditorField.TEXT in state.missingFields,
            supportingText = if (EditorField.TEXT in state.missingFields) ({ Text(required) }) else null,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.version,
            onValueChange = onVersionChange,
            label = { Text(stringResource(R.string.editor_version)) },
            singleLine = true,
            isError = EditorField.VERSION in state.missingFields,
            supportingText = if (EditorField.VERSION in state.missingFields) ({ Text(required) }) else null,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.editor_category), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VerseCategory.entries.forEach { category ->
                FilterChip(
                    selected = state.category == category,
                    onClick = { onCategoryChange(category) },
                    label = { Text(categoryLabel(category)) },
                )
            }
        }
        Button(
            onClick = onSave,
            enabled = !state.saving,
            modifier = Modifier.fillMaxWidth().height(52.dp).padding(top = 4.dp),
        ) {
            Text(stringResource(R.string.editor_save))
        }
        if (!state.isNew) {
            TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.editor_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (state.confirmDelete) {
        AlertDialog(
            onDismissRequest = onCancelDelete,
            title = { Text(stringResource(R.string.editor_delete_title)) },
            text = { Text(stringResource(R.string.editor_delete_message)) },
            confirmButton = { TextButton(onClick = onConfirmDelete) { Text(stringResource(R.string.editor_delete_confirm)) } },
            dismissButton = { TextButton(onClick = onCancelDelete) { Text(stringResource(R.string.memorization_action_cancel)) } },
        )
    }
}
