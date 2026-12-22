package com.panoplia.core.common

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** Fuente de la fecha y hora actuales. Se inyecta para poder fijarla en las pruebas. */
interface TimeProvider {
    fun now(): Instant
    fun today(): LocalDate
    fun zone(): ZoneId

    /** Emite la fecha de hoy y vuelve a emitir cuando cambia el día (o el usuario cambia la fecha). */
    fun observeToday(): Flow<LocalDate>
}

class SystemTimeProvider @Inject constructor() : TimeProvider {
    private val clock: Clock get() = Clock.systemDefaultZone()
    override fun now(): Instant = clock.instant()
    override fun today(): LocalDate = LocalDate.now(clock)
    override fun zone(): ZoneId = clock.zone
    override fun observeToday(): Flow<LocalDate> = pollDate(::today)
}

/**
 * Consulta la fecha cada pocos segundos en lugar de esperar hasta la medianoche: `delay` no
 * avanza mientras el teléfono duerme, así que una espera larga terminaría tarde.
 */
internal fun pollDate(today: () -> LocalDate): Flow<LocalDate> = flow {
    while (true) {
        emit(today())
        delay(DATE_POLL_MILLIS)
    }
}.distinctUntilChanged()

internal const val DATE_POLL_MILLIS = 5_000L
