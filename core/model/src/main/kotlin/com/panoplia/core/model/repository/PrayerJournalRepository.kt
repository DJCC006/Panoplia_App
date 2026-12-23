package com.panoplia.core.model.repository

import com.panoplia.core.model.GratitudeEntry
import com.panoplia.core.model.PrayerRequest
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Peticiones y gratitud (diario de oración). Las sesiones están en [PrayerRepository]. */
interface PrayerJournalRepository {
    /** Peticiones no archivadas: primero las pendientes (más recientes antes), luego las respondidas. */
    fun observeRequests(): Flow<List<PrayerRequest>>

    suspend fun addRequest(request: PrayerRequest): Long

    /** Devuelve false si ya estaba respondida o no existe. */
    suspend fun markAnswered(id: Long, date: LocalDate, note: String?): Boolean

    suspend fun archiveRequest(id: Long)

    /** Entradas de gratitud más recientes primero. */
    fun observeGratitude(limit: Int): Flow<List<GratitudeEntry>>

    suspend fun addGratitude(entry: GratitudeEntry): Long

    suspend fun deleteGratitude(id: Long)
}
