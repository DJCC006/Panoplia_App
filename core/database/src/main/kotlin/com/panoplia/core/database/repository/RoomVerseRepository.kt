package com.panoplia.core.database.repository

import com.panoplia.core.database.dao.VerseDao
import com.panoplia.core.database.toEntity
import com.panoplia.core.database.toModel
import com.panoplia.core.model.Card
import com.panoplia.core.model.Verse
import com.panoplia.core.model.VerseWithCard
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

    override fun observeVersesWithCards(): Flow<List<VerseWithCard>> =
        dao.observeAllWithCards().map { list -> list.mapNotNull { it.toModel() } }

    override suspend fun getVerse(id: Long): Verse? = dao.getById(id)?.toModel()

    override suspend fun getVerseWithCard(verseId: Long): VerseWithCard? = dao.getWithCard(verseId)?.toModel()

    override suspend fun addVerse(verse: Verse): Long =
        dao.insertVerseWithCard(
            verse = verse.toEntity(System.currentTimeMillis()),
            cardTemplate = Card(verseId = 0).toEntity(),
        )

    override suspend fun updateVerse(verse: Verse) = dao.updateVerse(
        id = verse.id,
        reference = verse.reference,
        text = verse.text,
        version = verse.version,
        category = verse.category.name,
        armorPieceId = verse.armorPieceId?.value,
    )

    override suspend fun deleteVerse(id: Long) = dao.deleteById(id)

    override fun observeCard(verseId: Long): Flow<Card?> = dao.observeCard(verseId).map { it?.toModel() }

    override suspend fun updateCard(card: Card) = dao.updateCard(card.toEntity())

    override fun observeDueCards(today: LocalDate): Flow<List<Card>> =
        dao.observeDueCards(today.toEpochDay()).map { list -> list.map { it.toModel() } }

    override fun observeDueCount(today: LocalDate): Flow<Int> = dao.observeDueCount(today.toEpochDay())

    override suspend fun getDueVersesWithCards(today: LocalDate): List<VerseWithCard> =
        dao.getDueWithCards(today.toEpochDay()).mapNotNull { it.toModel() }

    override fun observeLearnedCount(from: LocalDate, to: LocalDate): Flow<Int> =
        dao.observeLearnedCount(from.toEpochDay(), to.toEpochDay())
}
