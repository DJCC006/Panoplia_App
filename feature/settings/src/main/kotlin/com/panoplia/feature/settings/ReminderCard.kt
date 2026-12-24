package com.panoplia.feature.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.panoplia.core.model.EveningReminderConfig
import com.panoplia.core.model.ReminderConfig
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.TimeSelectDialog
import com.panoplia.core.ui.component.formatTime
import java.time.LocalTime

@Composable
internal fun ReminderCard(
    reminder: ReminderConfig,
    onEnabledChange: (Boolean) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
    onHabitChange: (String) -> Unit,
) {
    ReminderCardBase(
        title = stringResource(R.string.settings_reminder),
        description = stringResource(R.string.settings_reminder_description),
        dialogTitle = stringResource(R.string.settings_reminder_time_dialog),
        enabled = reminder.enabled,
        time = reminder.time,
        onEnabledChange = onEnabledChange,
        onTimeChange = onTimeChange,
    ) {
        SettingsTextField(
            value = reminder.habit,
            onValueChange = onHabitChange,
            maxLength = SettingsViewModel.REMINDER_HABIT_MAX_LENGTH,
            label = stringResource(R.string.settings_reminder_habit),
            supportingText = stringResource(R.string.settings_reminder_habit_hint),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Recordatorio de la noche: cierre del día y, los domingos, revisión semanal (D-063). */
@Composable
internal fun EveningReminderCard(
    reminder: EveningReminderConfig,
    onEnabledChange: (Boolean) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
) {
    ReminderCardBase(
        title = stringResource(R.string.settings_evening_reminder),
        description = stringResource(R.string.settings_evening_reminder_description),
        dialogTitle = stringResource(R.string.settings_evening_reminder_time_dialog),
        enabled = reminder.enabled,
        time = reminder.time,
        onEnabledChange = onEnabledChange,
        onTimeChange = onTimeChange,
    )
}

@Composable
private fun ReminderCardBase(
    title: String,
    description: String,
    dialogTitle: String,
    enabled: Boolean,
    time: LocalTime,
    onEnabledChange: (Boolean) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
    extra: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    var notificationsAllowed by remember { mutableStateOf(true) }
    var choosingTime by rememberSaveable { mutableStateOf(false) }
    // El permiso puede cambiar fuera de la app: se comprueba cada vez que se vuelve a ella.
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose { }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsAllowed = granted
    }

    InfoCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = enabled, role = Role.Switch) { checked ->
                    onEnabledChange(checked)
                    if (checked && !notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(checked = enabled, onCheckedChange = null)
        }
        Text(
            description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (enabled) {
            if (!notificationsAllowed) {
                Text(
                    stringResource(R.string.settings_reminder_blocked),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    },
                ) { Text(stringResource(R.string.settings_reminder_open_system)) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.settings_reminder_time), modifier = Modifier.weight(1f))
                Text(formatTime(time), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { choosingTime = true }) { Text(stringResource(R.string.settings_reminder_change_time)) }
            }
            extra()
        }
    }

    if (choosingTime) {
        TimeSelectDialog(
            title = dialogTitle,
            initial = time,
            onConfirm = {
                choosingTime = false
                onTimeChange(it)
            },
            onDismiss = { choosingTime = false },
        )
    }
}

/**
 * Campo que se guarda mientras se escribe. Con el foco muestra el texto local: el valor
 * guardado vuelve de la base de datos con retraso y pisaría las letras recién escritas.
 */
@Composable
internal fun SettingsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    maxLength: Int,
    modifier: Modifier = Modifier,
    label: String? = null,
    supportingText: String? = null,
) {
    var draft by rememberSaveable { mutableStateOf(value) }
    var focused by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = if (focused) draft else value,
        onValueChange = {
            draft = it.take(maxLength)
            onValueChange(draft)
        },
        singleLine = true,
        label = label?.let { { Text(it) } },
        supportingText = supportingText?.let { { Text(it) } },
        modifier = modifier.onFocusChanged {
            if (it.isFocused && !focused) draft = value
            focused = it.isFocused
        },
    )
}
