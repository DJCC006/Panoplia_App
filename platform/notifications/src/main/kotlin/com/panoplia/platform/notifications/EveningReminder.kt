package com.panoplia.platform.notifications

import android.content.Context
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.weekStart
import com.panoplia.core.model.EveningReminderConfig
import com.panoplia.core.model.repository.LifeRuleRepository
import com.panoplia.core.model.repository.SettingsRepository
import com.panoplia.core.model.repository.WeeklyGoalRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalTime
import javax.inject.Inject

/**
 * Recordatorio de la noche (Fase 3, D-063). Avisa del cierre del día si hay reglas de vida sin
 * check-in y, los domingos, de la revisión semanal si la próxima semana aún no tiene plan. Si
 * no queda nada de eso, no avisa. Su alarma es independiente de la del recordatorio diario.
 */
class EveningReminder @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val lifeRuleRepository: LifeRuleRepository,
    private val weeklyGoalRepository: WeeklyGoalRepository,
    private val timeProvider: TimeProvider,
    private val notifier: ReminderNotifier,
) {
    /** Mantiene la alarma al día con los ajustes (también al importar un respaldo). No termina. */
    suspend fun keepInSync() {
        settingsRepository.observe().map { it.eveningReminder }.distinctUntilChanged().collect { schedule(it.enabled, it.time) }
    }

    /** Vuelve a programar con los ajustes actuales: tras reiniciar o cambiar la hora del teléfono. */
    suspend fun reschedule() = currentConfig().let { schedule(it.enabled, it.time) }

    /** Llega la hora: avisa si falta el cierre o la revisión, y programa el aviso de mañana. */
    suspend fun onAlarm() {
        val config = currentConfig()
        if (config.enabled) {
            val today = timeProvider.today()
            val ruleIds = lifeRuleRepository.observeActiveRules().first().map { it.id }.toSet()
            val checks = lifeRuleRepository.observeChecks(today).first()
            val closingPending = ruleIds.isNotEmpty() && checks.keys.none { it in ruleIds }
            val reviewPending = today.dayOfWeek == DayOfWeek.SUNDAY &&
                weeklyGoalRepository.observeTarget(today.weekStart().plusWeeks(1)).first() == null
            if (closingPending || reviewPending) notifier.showEvening(closingPending, reviewPending)
        }
        schedule(config.enabled, config.time)
    }

    private suspend fun currentConfig(): EveningReminderConfig = settingsRepository.observe().first().eveningReminder

    private fun schedule(enabled: Boolean, time: LocalTime) =
        scheduleDailyAlarm(context, REQUEST_CODE, EveningAlarmReceiver::class.java, enabled, time, timeProvider)

    private companion object {
        const val REQUEST_CODE = 1
    }
}
