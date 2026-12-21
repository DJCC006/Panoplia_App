package com.panoplia.core.model.repository

import com.panoplia.core.model.Card
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseWithCard
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Versículos y sus tarjetas de repaso. Implementación en :core:database. */
interface VerseRepository {
    fun observeVerses(): Flow<List<Verse>>
    fun observeVersesWithCards(): Flow<List<VerseWithCard>>
    suspend fun getVerse(id: Long): Verse?
    suspend fun getVerseWithCard(verseId: Long): VerseWithCard?
    /** Inserta el versículo y crea su tarjeta en etapa NEW. Devuelve el id del versículo. */
    suspend fun addVerse(verse: Verse): Long
    suspend fun updateVerse(verse: Verse)
    suspend fun deleteVerse(id: Long)

    fun observeCard(verseId: Long): Flow<Card?>
    suspend fun updateCard(card: Card)
    fun observeDueCards(today: LocalDate): Flow<List<Card>>
    fun observeDueCount(today: LocalDate): Flow<Int>
    /** Tarjetas vencidas con su versículo, ordenadas por vencimiento (instantánea para una sesión). */
    suspend fun getDueVersesWithCards(today: LocalDate): List<VerseWithCard>
    /** Versículos cuyo aprendizaje terminó entre [from] y [to], ambos incluidos. */
    fun observeLearnedCount(from: LocalDate, to: LocalDate): Flow<Int>
}
