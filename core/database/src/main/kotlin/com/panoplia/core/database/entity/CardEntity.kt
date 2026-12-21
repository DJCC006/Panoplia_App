package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = VerseEntity::class,
            parentColumns = ["id"],
            childColumns = ["verse_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["verse_id"], unique = true), Index(value = ["due_date"]), Index(value = ["learned_at"])],
)
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "verse_id") val verseId: Long,
    /** Nombre del enum CardStage. */
    val stage: String,
    /** Días desde la época (LocalDate.toEpochDay); null si no tiene repaso programado. */
    @ColumnInfo(name = "due_date") val dueEpochDay: Long?,
    @ColumnInfo(name = "interval_days") val intervalDays: Int,
    @ColumnInfo(name = "ease_factor") val easeFactor: Double,
    val repetitions: Int,
    val lapses: Int,
    /** Día (epochDay) en que terminó el aprendizaje. Añadido en la versión 2. */
    @ColumnInfo(name = "learned_at") val learnedEpochDay: Long? = null,
)
