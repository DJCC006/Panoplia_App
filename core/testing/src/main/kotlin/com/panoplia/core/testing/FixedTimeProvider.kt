package com.panoplia.core.testing

import com.panoplia.core.common.TimeProvider
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class FixedTimeProvider(var date: LocalDate) : TimeProvider {
    override fun now(): Instant = date.atStartOfDay(zone()).toInstant()
    override fun today(): LocalDate = date
    override fun zone(): ZoneId = ZoneId.of("UTC")
}
