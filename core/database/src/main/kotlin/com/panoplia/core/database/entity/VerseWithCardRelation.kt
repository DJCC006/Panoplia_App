package com.panoplia.core.database.entity

import androidx.room.Embedded
import androidx.room.Relation

data class VerseWithCardRelation(
    @Embedded val verse: VerseEntity,
    @Relation(parentColumn = "id", entityColumn = "verse_id")
    val card: CardEntity?,
)
