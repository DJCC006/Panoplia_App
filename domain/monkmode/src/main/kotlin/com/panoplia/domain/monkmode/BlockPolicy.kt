package com.panoplia.domain.monkmode

import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.extension.LockState
import java.time.LocalDateTime
import java.time.LocalTime

/** Por qué no se puede abrir una app ahora. */
sealed interface BlockReason {
    data object MorningLock : BlockReason
    data class Schedule(val until: LocalTime) : BlockReason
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

    fun isActive(rule: BlockRule, now: LocalDateTime): Boolean {
        if (!rule.enabled) return false
        val time = now.toLocalTime()
        val today = now.dayOfWeek
        return when {
            rule.start == rule.end -> today in rule.days
            rule.start < rule.end -> today in rule.days && time >= rule.start && time < rule.end
            // Cruza la medianoche: la madrugada pertenece al día anterior.
            else -> (today in rule.days && time >= rule.start) || (today.minus(1) in rule.days && time < rule.end)
        }
    }

    /**
     * Decide si [packageName] está bloqueada. Las [essentials] (teléfono, alarma, ajustes,
     * pantalla de inicio…) no se bloquean nunca, aunque haya una regla sobre ellas.
     */
    fun reasonToBlock(
        packageName: String,
        essentials: Set<String>,
        state: LockState,
        config: MonkModeConfig,
        rules: List<BlockRule>,
        now: LocalDateTime,
    ): BlockReason? {
        if (packageName in essentials) return null
        if (state == LockState.LOCKED && packageName !in config.allowedPackages) return BlockReason.MorningLock
        return rules.firstOrNull { it.packageName == packageName && isActive(it, now) }?.let { BlockReason.Schedule(it.end) }
    }
}
