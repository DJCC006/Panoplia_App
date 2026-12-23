package com.panoplia.core.database.repository

import com.panoplia.core.database.dao.PrayerJournalDao
import com.panoplia.core.database.entity.GratitudeEntryEntity
import com.panoplia.core.database.entity.PrayerRequestEntity
import com.panoplia.core.model.GratitudeEntry
import com.panoplia.core.model.PrayerRequest
import com.panoplia.core.model.repository.PrayerJournalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class RoomPrayerJournalRepository @Inject constructor(
    private val dao: PrayerJournalDao,
) : PrayerJournalRepository {

    override fun observeRequests(): Flow<List<PrayerRequest>> =
        dao.observeRequests().map { list -> list.map { it.toModel() } }.distinctUntilChanged()

    override suspend fun addRequest(request: PrayerRequest): Long = dao.insertRequest(
        PrayerRequestEntity(
            text = request.text.trim(),
            createdOn = request.createdOn.toEpochDay(),
            answeredOn = request.answeredOn?.toEpochDay(),
            answerNote = request.answerNote,
            archived = request.archived,
        ),
    )

    override suspend fun markAnswered(id: Long, date: LocalDate, note: String?): Boolean =
        dao.markAnswered(id, date.toEpochDay(), note?.trim()?.ifEmpty { null }) > 0

    override suspend fun archiveRequest(id: Long) = dao.archive(id)

    override fun observeGratitude(limit: Int): Flow<List<GratitudeEntry>> =
        dao.observeGratitude(limit).map { list -> list.map { GratitudeEntry(it.id, LocalDate.ofEpochDay(it.epochDay), it.text) } }.distinctUntilChanged()

    override suspend fun addGratitude(entry: GratitudeEntry): Long =
        dao.insertGratitude(GratitudeEntryEntity(epochDay = entry.date.toEpochDay(), text = entry.text.trim()))

    override suspend fun deleteGratitude(id: Long) = dao.deleteGratitude(id)
}

private fun PrayerRequestEntity.toModel() = PrayerRequest(
    id = id,
    text = text,
    createdOn = LocalDate.ofEpochDay(createdOn),
    answeredOn = answeredOn?.let(LocalDate::ofEpochDay),
    answerNote = answerNote,
    archived = archived,
)
