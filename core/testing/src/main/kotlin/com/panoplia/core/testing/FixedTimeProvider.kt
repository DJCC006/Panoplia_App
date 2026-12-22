package com.panoplia.core.testing

import com.panoplia.core.common.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Cambiar [date] simula el paso de la medianoche. [time] es la hora que devuelve [now]. */
class FixedTimeProvider(date: LocalDate, var time: LocalTime = LocalTime.MIDNIGHT) : TimeProvider {
    private val current = MutableStateFlow(date)
    var date: LocalDate by current::value

    override fun now(): Instant = date.atTime(time).atZone(zone()).toInstant()
    override fun today(): LocalDate = date
    override fun zone(): ZoneId = ZoneId.of("UTC")
    override fun observeToday(): Flow<LocalDate> = current
}
