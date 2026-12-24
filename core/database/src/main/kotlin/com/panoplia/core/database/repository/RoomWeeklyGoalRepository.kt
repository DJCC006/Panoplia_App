package com.panoplia.core.database.repository

import androidx.room.withTransaction
import com.panoplia.core.database.PanopliaDatabase
import com.panoplia.core.database.entity.PlannedVerseEntity
import com.panoplia.core.database.entity.WeeklyGoalEntity
import com.panoplia.core.model.repository.WeeklyGoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

class RoomWeeklyGoalRepository @Inject constructor(
    private val db: PanopliaDatabase,
) : WeeklyGoalRepository {
    private val dao get() = db.weeklyGoalDao()

    override fun observeTarget(weekStart: LocalDate): Flow<Int?> {
        requireMonday(weekStart)
        return dao.observe(weekStart.toEpochDay()).map { it?.target }
    }

    override suspend fun setTarget(weekStart: LocalDate, target: Int) {
        requireMonday(weekStart)
        db.withTransaction { upsertTarget(weekStart, target) }
    }

    override fun observePlannedVerses(weekStart: LocalDate): Flow<List<Long>> {
        requireMonday(weekStart)
        return dao.observePlanned(weekStart.toEpochDay())
    }

    override suspend fun planWeek(weekStart: LocalDate, target: Int, verseIds: List<Long>) {
        requireMonday(weekStart)
        db.withTransaction {
            upsertTarget(weekStart, target)
            dao.clearPlanned(weekStart.toEpochDay())
            dao.insertPlanned(verseIds.distinct().mapIndexed { i, id -> PlannedVerseEntity(weekStart.toEpochDay(), id, i) })
        }
    }

    private suspend fun upsertTarget(weekStart: LocalDate, target: Int) {
        val existing = dao.get(weekStart.toEpochDay())
        dao.upsert(
            existing?.copy(target = target)
                ?: WeeklyGoalEntity(weekStartEpochDay = weekStart.toEpochDay(), target = target),
        )
    }

    private fun requireMonday(date: LocalDate) =
        require(date.dayOfWeek == DayOfWeek.MONDAY) { "weekStart debe ser lunes: $date" }
}
