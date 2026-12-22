package com.panoplia.core.common

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/** Fuente de la fecha y hora actuales. Se inyecta para poder fijarla en las pruebas. */
interface TimeProvider {
    fun now(): Instant
    fun today(): LocalDate
    fun zone(): ZoneId

    /** Emite la fecha de hoy y vuelve a emitir cuando cambia el día (o el usuario cambia la fecha). */
    fun observeToday(): Flow<LocalDate>

    /** Fecha y hora local sin segundos; vuelve a emitir cada minuto. */
    fun observeMinute(): Flow<LocalDateTime>
}

class SystemTimeProvider @Inject constructor() : TimeProvider {
    private val clock: Clock get() = Clock.systemDefaultZone()
    override fun now(): Instant = clock.instant()
    override fun today(): LocalDate = LocalDate.now(clock)
    override fun zone(): ZoneId = clock.zone
    override fun observeToday(): Flow<LocalDate> = pollChanges(::today)
    override fun observeMinute(): Flow<LocalDateTime> = pollChanges { LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES) }
}

/** Hora local actual según este reloj. */
fun TimeProvider.localNow(): LocalDateTime = LocalDateTime.ofInstant(now(), zone())

/**
 * Cronómetro en segundos que continúa desde [alreadyElapsed]. Mide con el reloj y no contando
 * esperas, para seguir siendo exacto si la pantalla se apaga y el teléfono duerme.
 */
fun TimeProvider.stopwatch(alreadyElapsed: Long = 0): Flow<Long> {
    return flow {
        val start = now()
        while (true) {
            delay(1_000)
            emit(alreadyElapsed + maxOf(0, ChronoUnit.SECONDS.between(start, now())))
        }
    }.distinctUntilChanged()
}

/**
 * Consulta el valor cada pocos segundos en lugar de esperar hasta la medianoche: `delay` no
 * avanza mientras el teléfono duerme, así que una espera larga terminaría tarde.
 */
internal fun <T> pollChanges(read: () -> T): Flow<T> = flow {
    while (true) {
        emit(read())
        delay(CLOCK_POLL_MILLIS)
    }
}.distinctUntilChanged()

internal const val CLOCK_POLL_MILLIS = 5_000L
