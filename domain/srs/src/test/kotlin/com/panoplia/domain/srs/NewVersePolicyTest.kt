package com.panoplia.domain.srs

import org.junit.Assert.assertEquals
import org.junit.Test

class NewVersePolicyTest {

    private val policy = NewVersePolicy()

    @Test
    fun `permite un versiculo nuevo bajo la meta y sin exceso de repasos`() {
        assertEquals(NewVerseDecision.ALLOWED, policy.decide(pendingReviews = 5, learnedThisWeek = 1, weeklyGoal = 2))
    }

    @Test
    fun `con la meta cumplida no sugiere mas`() {
        assertEquals(NewVerseDecision.WEEKLY_GOAL_REACHED, policy.decide(pendingReviews = 0, learnedThisWeek = 2, weeklyGoal = 2))
    }

    @Test
    fun `con mas de 20 repasos pendientes pausa los nuevos`() {
        assertEquals(NewVerseDecision.ALLOWED, policy.decide(pendingReviews = 20, learnedThisWeek = 0, weeklyGoal = 2))
        assertEquals(NewVerseDecision.TOO_MANY_PENDING_REVIEWS, policy.decide(pendingReviews = 21, learnedThisWeek = 0, weeklyGoal = 2))
    }

    @Test
    fun `el exceso de repasos tiene prioridad sobre la meta`() {
        assertEquals(NewVerseDecision.TOO_MANY_PENDING_REVIEWS, policy.decide(pendingReviews = 30, learnedThisWeek = 5, weeklyGoal = 2))
    }

    @Test
    fun `la meta se limita entre 1 y 5`() {
        assertEquals(1, policy.clampGoal(0))
        assertEquals(5, policy.clampGoal(9))
        assertEquals(3, policy.clampGoal(3))
        assertEquals(NewVerseDecision.WEEKLY_GOAL_REACHED, policy.decide(pendingReviews = 0, learnedThisWeek = 5, weeklyGoal = 10))
    }
}
