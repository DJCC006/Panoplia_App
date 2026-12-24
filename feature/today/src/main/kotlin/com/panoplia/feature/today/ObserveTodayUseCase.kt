package com.panoplia.feature.today

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.weekStart
import com.panoplia.core.model.repository.LifeRuleRepository
import com.panoplia.core.model.repository.PrayerRepository
import com.panoplia.core.model.repository.ReadingRepository
import com.panoplia.core.model.repository.WeeklyEntryRepository
import com.panoplia.core.model.repository.WeeklyGoalRepository
import java.time.DayOfWeek
import com.panoplia.domain.progression.ObserveArmorStatus
import com.panoplia.domain.progression.StreakCalculator
import com.panoplia.domain.srs.ObserveWeeklyGoalStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject

/** Combina lectura, racha, repasos pendientes, meta semanal y armadura en el resumen del día. */
class ObserveTodayUseCase @Inject constructor(
    private val readingRepository: ReadingRepository,
    private val prayerRepository: PrayerRepository,
    private val lifeRuleRepository: LifeRuleRepository,
    private val weeklyEntryRepository: WeeklyEntryRepository,
    private val weeklyGoalRepository: WeeklyGoalRepository,
    private val observeWeeklyGoalStatus: ObserveWeeklyGoalStatus,
    private val streakCalculator: StreakCalculator,
    private val observeArmorStatus: ObserveArmorStatus,
    private val timeProvider: TimeProvider,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<TodaySummary> = timeProvider.observeToday().flatMapLatest { today ->
        val reading = combine(readingRepository.observeLog(today), readingRepository.observeReadingDates()) { log, dates -> log to dates }
        val closing = combine(lifeRuleRepository.observeActiveRules(), lifeRuleRepository.observeChecks(today)) { rules, checks ->
            val ids = rules.map { it.id }.toSet()
            ClosingStatus(total = rules.size, checkedIn = checks.keys.any { it in ids }, kept = checks.count { it.key in ids && it.value })
        }
        val weekly = combine(
            observeWeeklyGoalStatus(),
            weeklyEntryRepository.observe(today.weekStart()),
            weeklyGoalRepository.observeTarget(today.weekStart().plusWeeks(1)),
        ) { goal, entry, nextTarget -> Triple(goal, entry, nextTarget != null) }
        combine(
            reading,
            weekly,
            prayerRepository.observeLogs(today),
            observeArmorStatus(),
            closing,
        ) { (log, readingDates), (weekly, weekEntry, nextWeekPlanned), prayers, armor, closingStatus ->
            val streak = streakCalculator.calculate(readingDates, today)
            TodaySummary(
                date = today,
                readingDone = log != null,
                readingPassage = log?.passage,
                dueReviews = weekly.pendingReviews,
                prayerMinutes = prayers.sumOf { it.minutes },
                streakDays = streak.days,
                streakAtRisk = !streak.activeToday && streak.days > 0,
                weeklyTarget = weekly.target,
                weeklyLearned = weekly.learned,
                newVerseDecision = weekly.decision,
                rank = armor.rank,
                averageLevel = armor.averageLevel,
                todayXp = armor.todayXp,
                closing = closingStatus,
                serviceDone = weekEntry.serviceDone,
                reflectionDone = weekEntry.reflectionDone,
                reviewDay = today.dayOfWeek == DayOfWeek.SUNDAY,
                nextWeekPlanned = nextWeekPlanned,
                pieceLevels = armor.pieces.map { PieceLevel(it.id, it.progress.level) },
                rankProgress = armor.rankProgress,
            )
        }
    }
}
