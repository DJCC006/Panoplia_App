package com.panoplia.domain.progression

import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.Grade
import com.panoplia.core.model.event.ProgressEvent
import java.time.LocalDate

/** De dónde sale un premio de XP. Los textos visibles viven en recursos de strings. */
enum class XpSource { READING, READING_NOTE, STREAK_MILESTONE, REVIEW, VERSE_LEARNED, VERSE_MASTERED, PRAYER }

/** Una cantidad de XP para una pieza, en un día y por un motivo. */
data class XpAward(
    val date: LocalDate,
    val piece: ArmorPieceId,
    val amount: Int,
    val source: XpSource,
)

/**
 * Convierte el registro de eventos en premios de XP aplicando [XpRules]. Es una función
 * pura: el mismo registro con las mismas reglas da siempre el mismo resultado, en orden
 * cronológico.
 */
class XpCalculator(private val rules: XpRules = XpRules()) {

    fun awards(events: List<ProgressEvent>): List<XpAward> {
        val awards = mutableListOf<XpAward>()
        events.groupBy { it.date }.toSortedMap().forEach { (date, dayEvents) ->
            awards += readingAwards(date, dayEvents.filterIsInstance<ProgressEvent.ReadingCompleted>())
            awards += prayerAwards(date, dayEvents.filterIsInstance<ProgressEvent.PrayerLogged>())
            dayEvents.forEach { event -> awards += memorizationAwards(event) }
        }
        awards += streakAwards(events.filterIsInstance<ProgressEvent.ReadingCompleted>().map { it.date }.toSortedSet())
        return awards.filter { it.amount > 0 }.sortedBy { it.date }
    }

    private fun readingAwards(date: LocalDate, readings: List<ProgressEvent.ReadingCompleted>): List<XpAward> {
        if (readings.isEmpty()) return emptyList()
        val result = mutableListOf(XpAward(date, ArmorPieceId.BELT_OF_TRUTH, rules.readingXp, XpSource.READING))
        if (readings.any { it.hasNote }) result += XpAward(date, ArmorPieceId.BELT_OF_TRUTH, rules.readingNoteBonusXp, XpSource.READING_NOTE)
        return result
    }

    private fun prayerAwards(date: LocalDate, prayers: List<ProgressEvent.PrayerLogged>): List<XpAward> {
        if (prayers.isEmpty()) return emptyList()
        val xp = (prayers.sumOf { it.minutes.coerceAtLeast(0) } * rules.prayerXpPerMinute).coerceAtMost(rules.prayerMaxXpPerDay)
        return listOf(XpAward(date, ArmorPieceId.PRAYER, xp, XpSource.PRAYER))
    }

    private fun memorizationAwards(event: ProgressEvent): List<XpAward> = when (event) {
        is ProgressEvent.ReviewGraded ->
            if (event.grade == Grade.AGAIN) emptyList()
            else listOf(XpAward(event.date, ArmorPieceId.SWORD_OF_THE_SPIRIT, rules.correctReviewXp, XpSource.REVIEW))
        is ProgressEvent.VerseLearned ->
            listOf(XpAward(event.date, ArmorPieceId.SWORD_OF_THE_SPIRIT, rules.verseLearnedXp, XpSource.VERSE_LEARNED))
        is ProgressEvent.VerseMastered -> buildList {
            add(XpAward(event.date, ArmorPieceId.SWORD_OF_THE_SPIRIT, rules.verseMasteredXp, XpSource.VERSE_MASTERED))
            val piece = event.armorPieceId
            if (piece != null && piece != ArmorPieceId.SWORD_OF_THE_SPIRIT) add(XpAward(event.date, piece, rules.verseMasteredXp, XpSource.VERSE_MASTERED))
        }
        is ProgressEvent.ReadingCompleted, is ProgressEvent.PrayerLogged -> emptyList()
    }

    /** Bonus cada vez que una racha de días seguidos con lectura llega a un múltiplo de [XpRules.streakMilestoneDays]. */
    private fun streakAwards(readingDates: Set<LocalDate>): List<XpAward> {
        val result = mutableListOf<XpAward>()
        var run = 0
        var previous: LocalDate? = null
        for (date in readingDates) {
            run = if (previous != null && previous.plusDays(1) == date) run + 1 else 1
            if (run % rules.streakMilestoneDays == 0) result += XpAward(date, ArmorPieceId.BELT_OF_TRUTH, rules.streakMilestoneXp, XpSource.STREAK_MILESTONE)
            previous = date
        }
        return result
    }
}
