package com.panoplia.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "review_logs",
    foreignKeys = [
        ForeignKey(
            entity = CardEntity::class,
            parentColumns = ["id"],
            childColumns = ["card_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["card_id"])],
)
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "card_id") val cardId: Long,
    @ColumnInfo(name = "reviewed_at") val reviewedAtEpochMillis: Long,
    /** Nombre del enum Grade. */
    val grade: String,
    /** Nombre del enum RecallMode. */
    @ColumnInfo(name = "recall_mode") val recallMode: String,
    @ColumnInfo(name = "duration_millis") val durationMillis: Long,
)
