package com.panoplia.domain.srs

/** Meta semanal y control de carga (sección 5). Valores configurables. */
data class NewVersePolicyConfig(
    val minWeeklyGoal: Int = 1,
    val maxWeeklyGoal: Int = 5,
    val defaultWeeklyGoal: Int = 2,
    /** Con más repasos pendientes que este número, se pausan los versículos nuevos. */
    val maxPendingReviews: Int = 20,
)

enum class NewVerseDecision {
    ALLOWED,
    /** Ya se alcanzó la meta semanal. */
    WEEKLY_GOAL_REACHED,
    /** Hay demasiados repasos pendientes: primero ponerse al día. */
    TOO_MANY_PENDING_REVIEWS,
}

class NewVersePolicy(private val config: NewVersePolicyConfig = NewVersePolicyConfig()) {

    fun clampGoal(goal: Int): Int = goal.coerceIn(config.minWeeklyGoal, config.maxWeeklyGoal)

    fun decide(pendingReviews: Int, learnedThisWeek: Int, weeklyGoal: Int): NewVerseDecision = when {
        pendingReviews > config.maxPendingReviews -> NewVerseDecision.TOO_MANY_PENDING_REVIEWS
        learnedThisWeek >= clampGoal(weeklyGoal) -> NewVerseDecision.WEEKLY_GOAL_REACHED
        else -> NewVerseDecision.ALLOWED
    }
}
