package com.panoplia.domain.reading

import com.panoplia.core.model.ReadingPlanConfig
import com.panoplia.core.model.ReadingPlanType

/** Pasaje sugerido: de [start] a [end], ambos incluidos (puede cruzar libros). */
data class PassageRange(val start: ChapterRef, val end: ChapterRef) {
    /** Texto de referencia, por ejemplo "Génesis 1-3" o "Génesis 50 - Éxodo 2". */
    fun label(): String = when {
        start == end -> "${start.book.name} ${start.chapter}"
        start.book == end.book -> "${start.book.name} ${start.chapter}-${end.chapter}"
        else -> "${start.book.name} ${start.chapter} - ${end.book.name} ${end.chapter}"
    }
}

/** Estado del plan para el día. */
sealed interface PlanSuggestion {
    /** Plan libre: no hay sugerencia. */
    data object Free : PlanSuggestion
    data class Read(val passage: PassageRange, val dayNumber: Int, val totalDays: Int) : PlanSuggestion
    /** El plan se terminó. */
    data object Completed : PlanSuggestion
}

/**
 * Sugiere el pasaje del día según el avance, no según el calendario: [completedDays] es el
 * número de días con lectura desde el inicio del plan. Un día sin leer no hace saltar el plan.
 */
class ReadingPlanner(private val oneYearDays: Int = 365) {

    init {
        require(oneYearDays in 1..BibleBooks.totalChapters) { "oneYearDays fuera de rango" }
    }

    fun suggestion(config: ReadingPlanConfig, completedDays: Int): PlanSuggestion {
        require(completedDays >= 0) { "completedDays no puede ser negativo" }
        return when (config.type) {
            ReadingPlanType.FREE -> PlanSuggestion.Free
            ReadingPlanType.BOOK -> bookSuggestion(config.bookId, completedDays)
            ReadingPlanType.ONE_YEAR -> oneYearSuggestion(completedDays)
        }
    }

    private fun bookSuggestion(bookId: Int?, completedDays: Int): PlanSuggestion {
        val book = bookId?.let(BibleBooks::byId) ?: return PlanSuggestion.Free
        if (completedDays >= book.chapters) return PlanSuggestion.Completed
        val chapter = ChapterRef(book, completedDays + 1)
        return PlanSuggestion.Read(PassageRange(chapter, chapter), dayNumber = completedDays + 1, totalDays = book.chapters)
    }

    /** Reparte los 1189 capítulos en [oneYearDays] porciones contiguas de tamaño casi igual. */
    private fun oneYearSuggestion(completedDays: Int): PlanSuggestion {
        if (completedDays >= oneYearDays) return PlanSuggestion.Completed
        val total = BibleBooks.totalChapters
        val first = (completedDays.toLong() * total / oneYearDays).toInt()
        val lastExclusive = ((completedDays + 1).toLong() * total / oneYearDays).toInt()
        val passage = PassageRange(BibleBooks.chapterAt(first), BibleBooks.chapterAt(lastExclusive - 1))
        return PlanSuggestion.Read(passage, dayNumber = completedDays + 1, totalDays = oneYearDays)
    }
}
