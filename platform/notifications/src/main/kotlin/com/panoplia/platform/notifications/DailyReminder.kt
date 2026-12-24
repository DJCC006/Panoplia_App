package com.panoplia.platform.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.ReminderConfig
import com.panoplia.core.model.repository.ReadingRepository
import com.panoplia.core.model.repository.SettingsRepository
import com.panoplia.core.model.repository.VerseRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalTime
import java.time.ZonedDateTime
import javax.inject.Inject

/**
 * Recordatorio diario (sección 6). Programa una sola alarma, la siguiente, a partir de los
 * ajustes guardados; cada aviso programa el del día siguiente. Repetir la programación es
 * inofensivo: siempre reemplaza la misma alarma.
 */
class DailyReminder @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val readingRepository: ReadingRepository,
    private val verseRepository: VerseRepository,
    private val timeProvider: TimeProvider,
    private val notifier: ReminderNotifier,
) {
    /** Mantiene la alarma al día con los ajustes (también al importar un respaldo). No termina. */
    suspend fun keepInSync() {
        settingsRepository.observe().map { it.reminder.enabled to it.reminder.time }.distinctUntilChanged().collect { (enabled, time) ->
            schedule(enabled, time)
        }
    }

    /** Vuelve a programar con los ajustes actuales: tras reiniciar o cambiar la hora del teléfono. */
    suspend fun reschedule() = currentConfig().let { schedule(it.enabled, it.time) }

    /** Llega la hora: avisa si queda algo por hacer hoy y programa el aviso de mañana. */
    suspend fun onAlarm() {
        val config = currentConfig()
        if (config.enabled) {
            val today = timeProvider.today()
            val readingDone = readingRepository.observeLog(today).first() != null
            val dueReviews = verseRepository.observeDueCount(today).first()
            if (!readingDone || dueReviews > 0) notifier.show(config.habit, readingDone, dueReviews)
        }
        schedule(config.enabled, config.time)
    }

    private suspend fun currentConfig(): ReminderConfig = settingsRepository.observe().first().reminder

    private fun schedule(enabled: Boolean, time: LocalTime) =
        scheduleDailyAlarm(context, REQUEST_CODE, ReminderAlarmReceiver::class.java, enabled, time, timeProvider)

    private companion object {
        const val REQUEST_CODE = 0
    }
}

/**
 * Programa (o cancela) la próxima alarma diaria a la hora [time]. Cada recordatorio usa su
 * propio [requestCode] y receptor, así que repetir la llamada reemplaza la misma alarma.
 */
internal fun scheduleDailyAlarm(
    context: Context,
    requestCode: Int,
    receiver: Class<*>,
    enabled: Boolean,
    time: LocalTime,
    timeProvider: TimeProvider,
) {
    val alarmManager = context.getSystemService(AlarmManager::class.java)
    val intent = PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, receiver),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    if (enabled) {
        val next = nextReminder(timeProvider.now().atZone(timeProvider.zone()), time)
        val triggerAt = next.toInstant().toEpochMilli()
        // Una alarma inexacta puede llegar hasta una hora tarde: solo se usa si el usuario quitó el permiso.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        }
    } else {
        alarmManager.cancel(intent)
    }
}

/** Próxima vez que el reloj marque [time], estrictamente después de [now]. */
internal fun nextReminder(now: ZonedDateTime, time: LocalTime): ZonedDateTime {
    val today = now.toLocalDate().atTime(time).atZone(now.zone)
    return if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
}
