package com.panoplia.core.common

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
}

class SystemTimeProvider @Inject constructor() : TimeProvider {
    private val clock: Clock get() = Clock.systemDefaultZone()
    override fun now(): Instant = clock.instant()
    override fun today(): LocalDate = LocalDate.now(clock)
    override fun zone(): ZoneId = clock.zone
}
