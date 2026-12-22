package com.panoplia.domain.progression

import com.panoplia.core.model.ArmorPieceId

/** Las siete piezas de Efesios 6:14-18, en el orden del pasaje. */
object ArmorPieces {
    val ALL: List<ArmorPieceId> = listOf(
        ArmorPieceId.BELT_OF_TRUTH,
        ArmorPieceId.BREASTPLATE_OF_RIGHTEOUSNESS,
        ArmorPieceId.GOSPEL_OF_PEACE,
        ArmorPieceId.SHIELD_OF_FAITH,
        ArmorPieceId.HELMET_OF_SALVATION,
        ArmorPieceId.SWORD_OF_THE_SPIRIT,
        ArmorPieceId.PRAYER,
    )
}
