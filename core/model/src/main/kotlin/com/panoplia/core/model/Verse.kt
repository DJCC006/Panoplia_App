package com.panoplia.core.model

/** Un versículo que el usuario pegó o importó (ver [com.panoplia.core.model.extension.VerseSource]). */
data class Verse(
    val id: Long = 0,
    val reference: String,
    val text: String,
    val version: String,
    val category: VerseCategory,
    /** Pieza de la armadura a la que va su XP al dominarlo (además de la Espada). */
    val armorPieceId: ArmorPieceId? = category.defaultArmorPiece,
)

/** Categoría temática de un versículo. Los textos visibles viven en recursos de strings. */
enum class VerseCategory(val defaultArmorPiece: ArmorPieceId?) {
    TRUTH(ArmorPieceId.BELT_OF_TRUTH),
    RIGHTEOUSNESS(ArmorPieceId.BREASTPLATE_OF_RIGHTEOUSNESS),
    PEACE(ArmorPieceId.GOSPEL_OF_PEACE),
    PROMISE(ArmorPieceId.SHIELD_OF_FAITH),
    IDENTITY(ArmorPieceId.HELMET_OF_SALVATION),
    HOPE(ArmorPieceId.HELMET_OF_SALVATION),
    PRAYER(ArmorPieceId.PRAYER),
    OTHER(null),
}
