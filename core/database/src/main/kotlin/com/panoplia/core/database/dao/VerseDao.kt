package com.panoplia.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.panoplia.core.database.entity.CardEntity
import com.panoplia.core.database.entity.VerseEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class VerseDao {
    @Query("SELECT * FROM verses ORDER BY created_at DESC")
    abstract fun observeAll(): Flow<List<VerseEntity>>

    @Query("SELECT * FROM verses WHERE id = :id")
    abstract suspend fun getById(id: Long): VerseEntity?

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
}
