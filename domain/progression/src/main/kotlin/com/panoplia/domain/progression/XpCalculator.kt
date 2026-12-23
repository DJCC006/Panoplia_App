package com.panoplia.domain.progression

import com.panoplia.core.common.weekStart
import com.panoplia.core.model.ArmorPieceId
import com.panoplia.core.model.Grade
import com.panoplia.core.model.event.ProgressEvent
import java.time.LocalDate

/** De dónde sale un premio de XP. Los textos visibles viven en recursos de strings. */
enum class XpSource { READING, READING_NOTE, STREAK_MILESTONE, REVIEW, VERSE_LEARNED, VERSE_MASTERED, PRAYER, LIFE_RULES, DAILY_MISSIONS, MONK_MODE, PRAYER_ANSWERED, GRATITUDE, SERVICE_ACTION, WEEKLY_REFLECTION, BLOCK_FREE_DAY }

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
        val answeredRequests = mutableSetOf<Long>()
        val serviceWeeks = mutableSetOf<LocalDate>()
        val reflectionWeeks = mutableSetOf<LocalDate>()
        events.groupBy { it.date }.toSortedMap().forEach { (date, dayEvents) ->
            awards += readingAwards(date, dayEvents.filterIsInstance<ProgressEvent.ReadingCompleted>())
            awards += prayerAwards(date, dayEvents.filterIsInstance<ProgressEvent.PrayerLogged>())
            awards += lifeRuleAwards(date, dayEvents.filterIsInstance<ProgressEvent.LifeRulesCheckedIn>())
            awards += dailyMissionAwards(date, dayEvents.filterIsInstance<ProgressEvent.DailyMissionsCompleted>())
            awards += gratitudeAwards(date, dayEvents.count { it is ProgressEvent.GratitudeLogged })
            dayEvents.filterIsInstance<ProgressEvent.PrayerAnswered>().forEach { event ->
                // Una petición da XP una sola vez, aunque el evento se repita.
                if (answeredRequests.add(event.requestId)) {
                    awards += XpAward(date, ArmorPieceId.SHIELD_OF_FAITH, rules.prayerAnsweredXp, XpSource.PRAYER_ANSWERED)
                }
            }
            if (dayEvents.any { it is ProgressEvent.BlockFreeDay }) {
                awards += XpAward(date, ArmorPieceId.BREASTPLATE_OF_RIGHTEOUSNESS, rules.blockFreeDayXp, XpSource.BLOCK_FREE_DAY)
            }
            // Servicio y reflexión: la primera de cada semana (lunes a domingo).
            if (dayEvents.any { it is ProgressEvent.ServiceActionDone } && serviceWeeks.add(date.weekStart())) {
                awards += XpAward(date, ArmorPieceId.GOSPEL_OF_PEACE, rules.serviceActionXp, XpSource.SERVICE_ACTION)
            }
            if (dayEvents.any { it is ProgressEvent.WeeklyReflectionWritten } && reflectionWeeks.add(date.weekStart())) {
                awards += XpAward(date, ArmorPieceId.HELMET_OF_SALVATION, rules.weeklyReflectionXp, XpSource.WEEKLY_REFLECTION)
            }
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

    private fun gratitudeAwards(date: LocalDate, entries: Int): List<XpAward> {
        val counted = entries.coerceAtMost(rules.gratitudeMaxEntriesPerDay)
        if (counted == 0) return emptyList()
        return listOf(XpAward(date, ArmorPieceId.SHIELD_OF_FAITH, counted * rules.gratitudeXp, XpSource.GRATITUDE))
    }

    /** Cuenta solo el último check-in del día: rehacerlo corrige, no suma. */
    private fun lifeRuleAwards(date: LocalDate, checkIns: List<ProgressEvent.LifeRulesCheckedIn>): List<XpAward> {
        val last = checkIns.lastOrNull() ?: return emptyList()
        val xp = (last.kept.coerceAtLeast(0) * rules.lifeRuleKeptXp).coerceAtMost(rules.lifeRulesMaxXpPerDay)
        return listOf(XpAward(date, ArmorPieceId.BREASTPLATE_OF_RIGHTEOUSNESS, xp, XpSource.LIFE_RULES))
    }

    /** Una vez por día, aunque el evento se registre dos veces. */
    private fun dailyMissionAwards(date: LocalDate, completions: List<ProgressEvent.DailyMissionsCompleted>): List<XpAward> {
        if (completions.isEmpty()) return emptyList()
        val bonus = listOf(ArmorPieceId.BELT_OF_TRUTH, ArmorPieceId.SWORD_OF_THE_SPIRIT, ArmorPieceId.PRAYER)
            .map { XpAward(date, it, rules.dailyMissionsBonusXpPerPiece, XpSource.DAILY_MISSIONS) }
        val monk = if (completions.any { it.monkModeOnTime }) {
            listOf(ArmorPieceId.BELT_OF_TRUTH, ArmorPieceId.PRAYER).map { XpAward(date, it, rules.monkModeOnTimeXpPerPiece, XpSource.MONK_MODE) }
        } else {
            emptyList()
        }
        return bonus + monk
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
        is ProgressEvent.ReadingCompleted, is ProgressEvent.PrayerLogged,
        is ProgressEvent.LifeRulesCheckedIn, is ProgressEvent.DailyMissionsCompleted,
        is ProgressEvent.PrayerAnswered, is ProgressEvent.GratitudeLogged,
        is ProgressEvent.ServiceActionDone, is ProgressEvent.WeeklyReflectionWritten,
        is ProgressEvent.BlockFreeDay -> emptyList()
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
