package com.panoplia.core.database.repository

import com.panoplia.core.database.dao.VerseDao
import com.panoplia.core.database.toEntity
import com.panoplia.core.database.toModel
import com.panoplia.core.model.Card
import com.panoplia.core.model.Verse
import com.panoplia.core.model.repository.VerseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

class RoomVerseRepository @Inject constructor(
    private val dao: VerseDao,
) : VerseRepository {

    override fun observeVerses(): Flow<List<Verse>> =
        dao.observeAll().map { list -> list.map { it.toModel() } }

    override suspend fun getVerse(id: Long): Verse? = dao.getById(id)?.toModel()

    override suspend fun addVerse(verse: Verse): Long =
        dao.insertVerseWithCard(
            verse = verse.toEntity(System.currentTimeMillis()),
            cardTemplate = Card(verseId = 0).toEntity(),
        )

    override suspend fun deleteVerse(id: Long) = dao.deleteById(id)

    override fun observeCard(verseId: Long): Flow<Card?> = dao.observeCard(verseId).map { it?.toModel() }

    override suspend fun updateCard(card: Card) = dao.updateCard(card.toEntity())

    override fun observeDueCards(today: LocalDate): Flow<List<Card>> =
        dao.observeDueCards(today.toEpochDay()).map { list -> list.map { it.toModel() } }

    override fun observeDueCount(today: LocalDate): Flow<Int> = dao.observeDueCount(today.toEpochDay())
}
