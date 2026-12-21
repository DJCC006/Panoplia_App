package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.panoplia.core.database.entity.CardEntity
import com.panoplia.core.database.entity.VerseEntity
import com.panoplia.core.database.entity.VerseWithCardRelation
import kotlinx.coroutines.flow.Flow

@Dao
abstract class VerseDao {
    @Query("SELECT * FROM verses ORDER BY created_at DESC")
    abstract fun observeAll(): Flow<List<VerseEntity>>

    @Transaction
    @Query("SELECT * FROM verses ORDER BY created_at DESC")
    abstract fun observeAllWithCards(): Flow<List<VerseWithCardRelation>>

    @Query("SELECT * FROM verses WHERE id = :id")
    abstract suspend fun getById(id: Long): VerseEntity?

    @Transaction
    @Query("SELECT * FROM verses WHERE id = :id")
    abstract suspend fun getWithCard(id: Long): VerseWithCardRelation?

    @Insert
    abstract suspend fun insertVerse(verse: VerseEntity): Long

    @Insert
    abstract suspend fun insertCard(card: CardEntity): Long

    /** Inserta el versículo y su tarjeta (con el verse_id asignado) en una sola transacción. */
    @Transaction
    open suspend fun insertVerseWithCard(verse: VerseEntity, cardTemplate: CardEntity): Long {
        val verseId = insertVerse(verse)
        insertCard(cardTemplate.copy(verseId = verseId))
        return verseId
    }

    @Query("UPDATE verses SET reference = :reference, text = :text, version = :version, category = :category, armor_piece_id = :armorPieceId WHERE id = :id")
    abstract suspend fun updateVerse(id: Long, reference: String, text: String, version: String, category: String, armorPieceId: String?)

    @Query("DELETE FROM verses WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    @Query("SELECT * FROM cards WHERE verse_id = :verseId")
    abstract fun observeCard(verseId: Long): Flow<CardEntity?>

    @Update
    abstract suspend fun updateCard(card: CardEntity)

    @Query("SELECT * FROM cards WHERE due_date IS NOT NULL AND due_date <= :epochDay ORDER BY due_date ASC")
    abstract fun observeDueCards(epochDay: Long): Flow<List<CardEntity>>

    @Query("SELECT COUNT(*) FROM cards WHERE due_date IS NOT NULL AND due_date <= :epochDay")
    abstract fun observeDueCount(epochDay: Long): Flow<Int>

    @Transaction
    @Query(
        "SELECT verses.* FROM verses INNER JOIN cards ON cards.verse_id = verses.id " +
            "WHERE cards.due_date IS NOT NULL AND cards.due_date <= :epochDay ORDER BY cards.due_date ASC, verses.id ASC",
    )
    abstract suspend fun getDueWithCards(epochDay: Long): List<VerseWithCardRelation>

    @Query("SELECT COUNT(*) FROM cards WHERE learned_at IS NOT NULL AND learned_at BETWEEN :fromEpochDay AND :toEpochDay")
    abstract fun observeLearnedCount(fromEpochDay: Long, toEpochDay: Long): Flow<Int>
}
