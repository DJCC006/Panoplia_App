package com.panoplia.core.model.repository

import com.panoplia.core.model.Card
import com.panoplia.core.model.Verse
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Versículos y sus tarjetas de repaso. Implementación en :core:database. */
interface VerseRepository {
    fun observeVerses(): Flow<List<Verse>>
    suspend fun getVerse(id: Long): Verse?
    /** Inserta el versículo y crea su tarjeta en etapa NEW. Devuelve el id del versículo. */
    suspend fun addVerse(verse: Verse): Long
    suspend fun deleteVerse(id: Long)

    fun observeCard(verseId: Long): Flow<Card?>
    suspend fun updateCard(card: Card)
    fun observeDueCards(today: LocalDate): Flow<List<Card>>
    fun observeDueCount(today: LocalDate): Flow<Int>
}
