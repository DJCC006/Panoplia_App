package com.panoplia.core.database.repository

import com.panoplia.core.database.dao.ReadingLogDao
import com.panoplia.core.database.toEntity
import com.panoplia.core.database.toModel
import com.panoplia.core.model.ReadingLog
import com.panoplia.core.model.repository.ReadingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class RoomReadingRepository @Inject constructor(
    private val dao: ReadingLogDao,
) : ReadingRepository {
    override suspend fun log(entry: ReadingLog): Long = dao.insert(entry.toEntity())

    override fun observeLog(date: LocalDate): Flow<ReadingLog?> =
        dao.observeForDay(date.toEpochDay()).map { it?.toModel() }

    override fun observeReadingDates(): Flow<Set<LocalDate>> =
        dao.observeEpochDays().map { days -> days.map(LocalDate::ofEpochDay).toSet() }
}
