package com.panoplia.platform.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.panoplia.core.common.DispatcherProvider
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/** La alarma del recordatorio llegó. */
@AndroidEntryPoint
class ReminderAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var reminder: DailyReminder
    @Inject lateinit var dispatchers: DispatcherProvider

    override fun onReceive(context: Context, intent: Intent) = runAsync(dispatchers) { reminder.onAlarm() }
}

/** La alarma del recordatorio de la noche llegó. */
@AndroidEntryPoint
class EveningAlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var reminder: EveningReminder
    @Inject lateinit var dispatchers: DispatcherProvider

    override fun onReceive(context: Context, intent: Intent) = runAsync(dispatchers) { reminder.onAlarm() }
}

/** Reinicio, actualización de la app o cambio de hora o zona horaria: reprograma ambos avisos. */
@AndroidEntryPoint
class ReminderRescheduleReceiver : BroadcastReceiver() {
    @Inject lateinit var reminder: DailyReminder
    @Inject lateinit var evening: EveningReminder
    @Inject lateinit var dispatchers: DispatcherProvider

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in ACTIONS) {
            runAsync(dispatchers) {
                reminder.reschedule()
                evening.reschedule()
            }
        }
    }

    private companion object {
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}

/** Mantiene vivo el proceso mientras [block] lee la base de datos. */
private fun BroadcastReceiver.runAsync(dispatchers: DispatcherProvider, block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(dispatchers.default).launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}
