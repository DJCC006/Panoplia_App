package com.panoplia.core.database.repository

import androidx.room.withTransaction
import com.panoplia.core.database.PanopliaDatabase
import com.panoplia.core.database.entity.WeeklyEntryEntity
import com.panoplia.core.model.ServiceKind
import com.panoplia.core.model.WeeklyEntry
import com.panoplia.core.model.repository.WeeklyEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

class RoomWeeklyEntryRepository @Inject constructor(
    private val db: PanopliaDatabase,
) : WeeklyEntryRepository {
    private val dao get() = db.weeklyEntryDao()

    override fun observe(weekStart: LocalDate): Flow<WeeklyEntry> {
        requireMonday(weekStart)
        return dao.observe(weekStart.toEpochDay()).map { it?.toModel() ?: WeeklyEntry(weekStart) }.distinctUntilChanged()
    }

    override suspend fun saveServiceAction(weekStart: LocalDate, kind: ServiceKind, note: String?, date: LocalDate) =
        update(weekStart) { it.copy(serviceKind = kind.name, serviceNote = note?.trim()?.ifEmpty { null }, serviceDoneOn = it.serviceDoneOn ?: date.toEpochDay()) }

    override suspend fun saveReflection(weekStart: LocalDate, text: String, date: LocalDate) =
        update(weekStart) { it.copy(reflection = text.trim().ifEmpty { null }, reflectionOn = date.toEpochDay()) }

    private suspend fun update(weekStart: LocalDate, transform: (WeeklyEntryEntity) -> WeeklyEntryEntity) {
        requireMonday(weekStart)
        db.withTransaction {
            val current = dao.get(weekStart.toEpochDay()) ?: WeeklyEntryEntity(weekStartEpochDay = weekStart.toEpochDay())
            dao.upsert(transform(current))
        }
    }

    private fun requireMonday(date: LocalDate) =
        require(date.dayOfWeek == DayOfWeek.MONDAY) { "weekStart debe ser lunes: $date" }
}

private fun WeeklyEntryEntity.toModel() = WeeklyEntry(
    weekStart = LocalDate.ofEpochDay(weekStartEpochDay),
    serviceKind = ServiceKind.entries.firstOrNull { it.name == serviceKind },
    serviceNote = serviceNote,
    serviceDoneOn = serviceDoneOn?.let(LocalDate::ofEpochDay),
    reflection = reflection,
    reflectionOn = reflectionOn?.let(LocalDate::ofEpochDay),
)
