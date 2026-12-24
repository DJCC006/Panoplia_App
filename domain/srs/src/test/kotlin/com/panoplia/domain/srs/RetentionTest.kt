package com.panoplia.domain.srs

import com.panoplia.core.model.Grade
import com.panoplia.core.model.RecallMode
import com.panoplia.core.model.ReviewLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RetentionTest {
    private fun log(grade: Grade) = ReviewLog(cardId = 1, reviewedAtEpochMillis = 0, grade = grade, recallMode = RecallMode.REFERENCE_TO_TEXT, durationMillis = 0)

    @Test
    fun `cuenta Bien y Facil sobre el total y redondea`() {
        val retention = Retention.of(listOf(Grade.GOOD, Grade.EASY, Grade.HARD).map(::log))
        assertEquals(2, retention.successful)
        assertEquals(3, retention.total)
        assertEquals(67, retention.percent)
    }

    @Test
    fun `sin repasos no hay porcentaje`() {
        assertNull(Retention.of(emptyList()).percent)
        assertEquals(0, Retention.of(listOf(log(Grade.AGAIN))).percent)
    }
}
