package com.panoplia.core.model

import java.time.DayOfWeek
import java.time.LocalTime

/** Bloqueo matutino (sección 8.2). Entre [start] y [deadline] del mismo día. */
data class MonkModeConfig(
    val enabled: Boolean = false,
    val start: LocalTime = LocalTime.of(5, 0),
    /** Desbloqueo automático: a esta hora se libera el teléfono aunque falte el circuito. */
    val deadline: LocalTime = LocalTime.of(9, 0),
    val minReadingMinutes: Int = 5,
    val minPrayerMinutes: Int = 5,
    /** Apps que se pueden usar durante el bloqueo, además de las esenciales del sistema. */
    val allowedPackages: Set<String> = emptySet(),
)

/**
 * Bloqueo de una app por horario. Si [end] es anterior a [start], cruza la medianoche y
 * [days] se refiere al día en que empieza. Si son iguales, dura todo el día.
 */
data class BlockRule(
    val id: Long = 0,
    val packageName: String,
    val appName: String,
    val start: LocalTime = LocalTime.of(9, 0),
    val end: LocalTime = LocalTime.of(18, 0),
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val enabled: Boolean = true,
)
