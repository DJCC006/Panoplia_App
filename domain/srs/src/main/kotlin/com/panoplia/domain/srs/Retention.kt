package com.panoplia.domain.srs

import com.panoplia.core.model.Grade
import com.panoplia.core.model.ReviewLog
import kotlin.math.roundToInt

/** Retención (sección 7): repasos calificados "Bien" o "Fácil" sobre el total de repasos. */
data class Retention(val successful: Int, val total: Int) {
    /** Porcentaje redondeado, o null si no hubo repasos. */
    val percent: Int? get() = if (total == 0) null else (successful * 100.0 / total).roundToInt()

    companion object {
        fun of(logs: List<ReviewLog>) = Retention(
            successful = logs.count { it.grade == Grade.GOOD || it.grade == Grade.EASY },
            total = logs.size,
        )
    }
}
