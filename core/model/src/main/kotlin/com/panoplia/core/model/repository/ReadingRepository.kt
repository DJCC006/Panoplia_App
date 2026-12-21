package com.panoplia.core.model.repository

import com.panoplia.core.model.ReadingLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface ReadingRepository {
    suspend fun log(entry: ReadingLog): Long
    fun observeLog(date: LocalDate): Flow<ReadingLog?>
    /** Fechas con lectura registrada (para racha y calendario). */
    fun observeReadingDates(): Flow<Set<LocalDate>>
}
