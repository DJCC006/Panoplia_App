package com.panoplia.core.testing

import com.panoplia.core.common.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Cambiar [date] simula el paso de la medianoche y cambiar [time], el de las horas.
 * [elapsedMillis] suma el tiempo virtual de la prueba a [now] (para cronómetros).
 */
class FixedTimeProvider(date: LocalDate, time: LocalTime = LocalTime.MIDNIGHT) : TimeProvider {
    private val current = MutableStateFlow(date.atTime(time))
    var elapsedMillis: () -> Long = { 0 }

    var date: LocalDate
        get() = current.value.toLocalDate()
        set(value) { current.value = value.atTime(time) }
    var time: LocalTime
        get() = current.value.toLocalTime()
        set(value) { current.value = date.atTime(value) }

    override fun now(): Instant = current.value.atZone(zone()).toInstant().plusMillis(elapsedMillis())
    override fun today(): LocalDate = date
    override fun zone(): ZoneId = ZoneId.of("UTC")
    override fun observeToday(): Flow<LocalDate> = current.map { it.toLocalDate() }.distinctUntilChanged()
    override fun observeMinute(): Flow<LocalDateTime> = current
}
