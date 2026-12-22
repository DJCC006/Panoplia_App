package com.panoplia.core.common

import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TimeProviderTest {

    @Test
    fun `la fecha se emite una vez y de nuevo al cambiar el dia`() = runTest {
        var date = LocalDate.of(2026, 12, 20)
        pollChanges { date }.test {
            assertEquals(LocalDate.of(2026, 12, 20), awaitItem())
            this@runTest.advanceTimeBy(10 * CLOCK_POLL_MILLIS)
            expectNoEvents()
            date = date.plusDays(1)
            assertEquals(LocalDate.of(2026, 12, 21), awaitItem())
        }
    }
}
