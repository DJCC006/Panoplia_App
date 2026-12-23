package com.panoplia.domain.monkmode

import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.SiteRule
import com.panoplia.core.model.extension.LockState
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

/** Por qué no se puede abrir una app ahora. */
sealed interface BlockReason {
    data object MorningLock : BlockReason
    data class Schedule(val until: LocalTime) : BlockReason
    /** Sesión de enfoque en curso: bloquea toda la lista hasta que termine. */
    data class Focus(val until: LocalTime) : BlockReason
}

/** Reglas del bloqueo (sección 8). Funciones puras: el resultado depende solo de la hora y los datos. */
object BlockPolicy {

    /**
     * Estado del bloqueo matutino. Fuera de la franja siempre es IDLE: la hora límite libera el
     * teléfono pase lo que pase. Una franja sin duración válida no bloquea nunca.
     */
    fun lockState(config: MonkModeConfig, now: LocalTime, circuitDone: Boolean, emergencyExit: Boolean): LockState = when {
        !config.enabled || now < config.start || now >= config.deadline -> LockState.IDLE
        circuitDone || emergencyExit -> LockState.UNLOCKED
        else -> LockState.LOCKED
    }

    fun isActive(rule: BlockRule, now: LocalDateTime): Boolean = isActive(rule.enabled, rule.start, rule.end, rule.days, now)

    fun isActive(rule: SiteRule, now: LocalDateTime): Boolean = isActive(rule.enabled, rule.start, rule.end, rule.days, now)

    private fun isActive(enabled: Boolean, start: LocalTime, end: LocalTime, days: Set<DayOfWeek>, now: LocalDateTime): Boolean {
        if (!enabled) return false
        val time = now.toLocalTime()
        val today = now.dayOfWeek
        return when {
            start == end -> today in days
            start < end -> today in days && time >= start && time < end
            // Cruza la medianoche: la madrugada pertenece al día anterior.
            else -> (today in days && time >= start) || (today.minus(1) in days && time < end)
        }
    }

    /**
     * Decide si [packageName] está bloqueada. Las [essentials] (teléfono, alarma, ajustes,
     * pantalla de inicio…) no se bloquean nunca, aunque haya una regla sobre ellas. Con una
     * sesión de enfoque ([focusUntil] no nulo) se bloquea toda app de la lista, tenga o no su
     * horario activo o su interruptor encendido (D-059).
     */
    fun reasonToBlock(
        packageName: String,
        essentials: Set<String>,
        state: LockState,
        config: MonkModeConfig,
        rules: List<BlockRule>,
        now: LocalDateTime,
        focusUntil: LocalTime? = null,
    ): BlockReason? {
        if (packageName in essentials) return null
        if (state == LockState.LOCKED && packageName !in config.allowedPackages) return BlockReason.MorningLock
        if (focusUntil != null && rules.any { it.packageName == packageName }) return BlockReason.Focus(focusUntil)
        return rules.firstOrNull { it.packageName == packageName && isActive(it, now) }?.let { BlockReason.Schedule(it.end) }
    }

    /** Decide si el sitio [host] (de la barra de direcciones) está bloqueado; devuelve también el dominio de la regla. */
    fun reasonToBlockSite(host: String, rules: List<SiteRule>, now: LocalDateTime, focusUntil: LocalTime? = null): Pair<String, BlockReason>? {
        val listed = rules.filter { SiteMatcher.matches(host, it.domain) }
        if (focusUntil != null) listed.firstOrNull()?.let { return it.domain to BlockReason.Focus(focusUntil) }
        return listed.firstOrNull { isActive(it, now) }?.let { it.domain to BlockReason.Schedule(it.end) }
    }
}
