package com.panoplia.core.model.repository

import com.panoplia.core.model.PrayerLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface PrayerRepository {
    suspend fun log(entry: PrayerLog): Long
    fun observeLogs(date: LocalDate): Flow<List<PrayerLog>>
}
