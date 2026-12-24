package com.panoplia.feature.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.panoplia.core.model.ReadingPlanType
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.PrimaryButton
import com.panoplia.core.ui.component.SecondaryButton
import com.panoplia.core.ui.icon.PanopliaIcons
import com.panoplia.core.ui.theme.PanopliaSpacing
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.component.formatDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.FormatStyle

@Composable
fun SettingsRoute(
    onShowMessage: (String) -> Unit,
    onOpenMonkMode: () -> Unit,
    onOpenLifeRules: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // La lectura y escritura del archivo ocurren aquí; el ViewModel solo maneja texto.
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val success = runCatching {
                val json = viewModel.buildExport()
                withContext(Dispatchers.IO) { context.writeText(uri, json) }
            }.isSuccess
            viewModel.onExportResult(success)
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val content = runCatching { withContext(Dispatchers.IO) { context.readText(uri) } }.getOrNull()
            viewModel.requestImport(content)
        }
    }

    val messageText = state.message?.let { messageFor(it) }
    LaunchedEffect(state.message) {
        if (messageText != null) {
            onShowMessage(messageText)
            viewModel.onMessageShown()
        }
    }

    SettingsScreen(
        state = state,
        onSelectPlanType = viewModel::selectPlanType,
        onSelectBook = viewModel::selectBook,
        onRestartPlan = viewModel::restartPlan,
        onWeeklyGoalChange = viewModel::setWeeklyGoal,
        onBibleVersionChange = viewModel::onBibleVersionChange,
        onReminderEnabledChange = viewModel::setReminderEnabled,
        onReminderTimeChange = viewModel::setReminderTime,
        onReminderHabitChange = viewModel::setReminderHabit,
        onEveningEnabledChange = viewModel::setEveningReminderEnabled,
        onEveningTimeChange = viewModel::setEveningReminderTime,
        onOpenMonkMode = onOpenMonkMode,
        onOpenLifeRules = onOpenLifeRules,
        onExport = { exportLauncher.launch("panoplia-respaldo-${LocalDate.now()}.json") },
        onImport = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
        onConfirmImport = viewModel::confirmImport,
        onCancelImport = viewModel::cancelImport,
    )
}

@Composable
private fun messageFor(message: BackupMessage): String = stringResource(
    when (message) {
        BackupMessage.EXPORTED -> R.string.backup_exported
        BackupMessage.EXPORT_FAILED -> R.string.backup_export_failed
        BackupMessage.IMPORTED -> R.string.backup_imported
        BackupMessage.IMPORT_INVALID -> R.string.backup_import_invalid
        BackupMessage.IMPORT_FAILED -> R.string.backup_import_failed
    },
)

private fun Context.writeText(uri: Uri, text: String) {
    contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
        ?: error("No se pudo abrir el archivo")
}

private fun Context.readText(uri: Uri): String =
    contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: error("No se pudo abrir el archivo")

@Composable
internal fun SettingsScreen(
    state: SettingsUiState,
    onSelectPlanType: (ReadingPlanType) -> Unit,
    onSelectBook: (Int) -> Unit,
    onRestartPlan: () -> Unit,
    onWeeklyGoalChange: (Int) -> Unit,
    onBibleVersionChange: (String) -> Unit,
    onReminderEnabledChange: (Boolean) -> Unit,
    onReminderTimeChange: (LocalTime) -> Unit,
    onReminderHabitChange: (String) -> Unit,
    onEveningEnabledChange: (Boolean) -> Unit,
    onEveningTimeChange: (LocalTime) -> Unit,
    onOpenMonkMode: () -> Unit,
    onOpenLifeRules: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onConfirmImport: () -> Unit,
    onCancelImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.loading) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PanopliaSpacing.ScreenHorizontal, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(PanopliaSpacing.BetweenCards),
    ) {
        ScreenHeader(title = stringResource(R.string.settings_title))

        InfoCard {
            Text(stringResource(R.string.settings_plan), style = MaterialTheme.typography.titleMedium)
            PlanPicker(state.settings.readingPlan, onSelectPlanType, onSelectBook)
            val start = state.settings.readingPlan.startDate
            if (state.settings.readingPlan.type != ReadingPlanType.FREE && start != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.settings_plan_started, formatDate(start, FormatStyle.LONG)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onRestartPlan) { Text(stringResource(R.string.settings_plan_restart)) }
                }
            }
        }

        InfoCard {
            Text(stringResource(R.string.settings_goal), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_goal_description), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            GoalStepper(goal = state.weeklyGoal, onChange = onWeeklyGoalChange)
        }

        ReminderCard(
            reminder = state.settings.reminder,
            onEnabledChange = onReminderEnabledChange,
            onTimeChange = onReminderTimeChange,
            onHabitChange = onReminderHabitChange,
        )

        EveningReminderCard(
            reminder = state.settings.eveningReminder,
            onEnabledChange = onEveningEnabledChange,
            onTimeChange = onEveningTimeChange,
        )

        InfoCard {
            Text(stringResource(R.string.settings_liferules), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_liferules_description), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SecondaryButton(stringResource(R.string.settings_liferules_open), onClick = onOpenLifeRules, modifier = Modifier.padding(top = 4.dp))
        }

        InfoCard {
            Text(stringResource(R.string.settings_monkmode), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_monkmode_description), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SecondaryButton(stringResource(R.string.settings_monkmode_open), onClick = onOpenMonkMode, modifier = Modifier.padding(top = 4.dp))
        }

        InfoCard {
            Text(stringResource(R.string.settings_version), style = MaterialTheme.typography.titleMedium)
            SettingsTextField(
                value = state.settings.bibleVersion,
                onValueChange = onBibleVersionChange,
                maxLength = SettingsViewModel.BIBLE_VERSION_MAX_LENGTH,
                supportingText = stringResource(R.string.settings_version_hint),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        InfoCard {
            Text(stringResource(R.string.settings_backup), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.settings_backup_description), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
                PrimaryButton(stringResource(R.string.settings_export), onClick = onExport, enabled = !state.busy, icon = PanopliaIcons.Backup, modifier = Modifier.weight(1f))
                SecondaryButton(stringResource(R.string.settings_import), onClick = onImport, enabled = !state.busy, modifier = Modifier.weight(1f))
            }
        }

        Text(
            stringResource(R.string.settings_privacy),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (state.pendingImport != null) {
        AlertDialog(
            onDismissRequest = onCancelImport,
            title = { Text(stringResource(R.string.backup_import_confirm_title)) },
            text = { Text(stringResource(R.string.backup_import_confirm_message)) },
            confirmButton = { TextButton(onClick = onConfirmImport) { Text(stringResource(R.string.backup_import_confirm)) } },
            dismissButton = { TextButton(onClick = onCancelImport) { Text(stringResource(R.string.settings_action_cancel)) } },
        )
    }
}
