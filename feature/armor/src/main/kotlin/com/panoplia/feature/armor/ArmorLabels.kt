package com.panoplia.feature.armor

import androidx.annotation.StringRes
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.domain.progression.XpSource

/** Textos de cada pieza. Una pieza desconocida (añadida en datos) muestra su id. */
internal data class PieceLabels(@param:StringRes val name: Int, @param:StringRes val passage: Int, @param:StringRes val howToEarn: Int)

internal fun pieceLabels(id: ArmorPieceId): PieceLabels? = when (id) {
    ArmorPieceId.BELT_OF_TRUTH -> PieceLabels(R.string.armor_piece_belt, R.string.armor_passage_v14, R.string.armor_earn_belt)
    ArmorPieceId.BREASTPLATE_OF_RIGHTEOUSNESS -> PieceLabels(R.string.armor_piece_breastplate, R.string.armor_passage_v14, R.string.armor_earn_breastplate)
    ArmorPieceId.GOSPEL_OF_PEACE -> PieceLabels(R.string.armor_piece_shoes, R.string.armor_passage_v15, R.string.armor_earn_shoes)
    ArmorPieceId.SHIELD_OF_FAITH -> PieceLabels(R.string.armor_piece_shield, R.string.armor_passage_v16, R.string.armor_earn_shield)
    ArmorPieceId.HELMET_OF_SALVATION -> PieceLabels(R.string.armor_piece_helmet, R.string.armor_passage_v17, R.string.armor_earn_helmet)
    ArmorPieceId.SWORD_OF_THE_SPIRIT -> PieceLabels(R.string.armor_piece_sword, R.string.armor_passage_v17, R.string.armor_earn_sword)
    ArmorPieceId.PRAYER -> PieceLabels(R.string.armor_piece_prayer, R.string.armor_passage_v18, R.string.armor_earn_prayer)
    else -> null
}

@StringRes
internal fun sourceLabel(source: XpSource): Int = when (source) {
    XpSource.READING -> R.string.armor_source_reading
    XpSource.READING_NOTE -> R.string.armor_source_reading_note
    XpSource.STREAK_MILESTONE -> R.string.armor_source_streak
    XpSource.REVIEW -> R.string.armor_source_review
    XpSource.VERSE_LEARNED -> R.string.armor_source_learned
    XpSource.VERSE_MASTERED -> R.string.armor_source_mastered
    XpSource.PRAYER -> R.string.armor_source_prayer
    XpSource.LIFE_RULES -> R.string.armor_source_life_rules
    XpSource.DAILY_MISSIONS -> R.string.armor_source_daily_missions
    XpSource.MONK_MODE -> R.string.armor_source_monk_mode
    XpSource.PRAYER_ANSWERED -> R.string.armor_source_prayer_answered
    XpSource.GRATITUDE -> R.string.armor_source_gratitude
    XpSource.SERVICE_ACTION -> R.string.armor_source_service
    XpSource.WEEKLY_REFLECTION -> R.string.armor_source_reflection
    XpSource.BLOCK_FREE_DAY -> R.string.armor_source_block_free
}
