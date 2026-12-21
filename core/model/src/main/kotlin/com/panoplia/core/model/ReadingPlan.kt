package com.panoplia.core.model

import java.time.LocalDate

/** Tipo de plan de lectura (sección 6). El plan solo sugiere; el usuario marca lo leído. */
enum class ReadingPlanType { FREE, BOOK, ONE_YEAR }

/** Plan elegido por el usuario. [bookId] solo aplica a [ReadingPlanType.BOOK]. */
data class ReadingPlanConfig(
    val type: ReadingPlanType = ReadingPlanType.FREE,
    val bookId: Int? = null,
    val startDate: LocalDate? = null,
)
