package com.panoplia.core.database.repository

import com.panoplia.core.database.dao.PrayerLogDao
import com.panoplia.core.database.toEntity
import com.panoplia.core.database.toModel
import com.panoplia.core.model.PrayerLog
import com.panoplia.core.model.repository.PrayerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class RoomPrayerRepository @Inject constructor(
    private val dao: PrayerLogDao,
) : PrayerRepository {
    override suspend fun log(entry: PrayerLog): Long = dao.insert(entry.toEntity())

    override fun observeLogs(date: LocalDate): Flow<List<PrayerLog>> =
        dao.observeForDay(date.toEpochDay()).map { logs -> logs.map { it.toModel() } }

    override fun observeRecentLogs(limit: Int): Flow<List<PrayerLog>> =
        dao.observeRecent(limit).map { logs -> logs.map { it.toModel() } }
}
