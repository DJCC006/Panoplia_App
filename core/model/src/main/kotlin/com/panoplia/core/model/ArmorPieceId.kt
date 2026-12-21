package com.panoplia.core.model

/**
 * Identificador estable de una pieza de la armadura. Las piezas son datos
 * (sección 2.3), por eso es un valor y no un enum: añadir una pieza no cambia la estructura.
 */
@JvmInline
value class ArmorPieceId(val value: String) {
    companion object {
        val BELT_OF_TRUTH = ArmorPieceId("belt_of_truth")
        val BREASTPLATE_OF_RIGHTEOUSNESS = ArmorPieceId("breastplate_of_righteousness")
        val GOSPEL_OF_PEACE = ArmorPieceId("gospel_of_peace")
        val SHIELD_OF_FAITH = ArmorPieceId("shield_of_faith")
        val HELMET_OF_SALVATION = ArmorPieceId("helmet_of_salvation")
        val SWORD_OF_THE_SPIRIT = ArmorPieceId("sword_of_the_spirit")
        val PRAYER = ArmorPieceId("prayer")
    }
}
