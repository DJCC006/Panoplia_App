package com.panoplia.domain.reading

import com.panoplia.core.model.ReadingPlanConfig
import com.panoplia.core.model.ReadingPlanType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingPlannerTest {

    private val planner = ReadingPlanner()

    @Test
    fun `el canon tiene 66 libros y 1189 capitulos`() {
        assertEquals(66, BibleBooks.all.size)
        assertEquals(1189, BibleBooks.totalChapters)
        assertEquals(929, BibleBooks.all.take(39).sumOf { it.chapters })
        assertEquals("Efesios", BibleBooks.byId(49)!!.name)
    }

    @Test
    fun `plan libre no sugiere nada`() {
        assertEquals(PlanSuggestion.Free, planner.suggestion(ReadingPlanConfig(ReadingPlanType.FREE), 10))
    }

    @Test
    fun `plan por libro sugiere un capitulo por dia de avance`() {
        val config = ReadingPlanConfig(ReadingPlanType.BOOK, bookId = 49) // Efesios, 6 capítulos
        val first = planner.suggestion(config, 0) as PlanSuggestion.Read
        assertEquals("Efesios 1", first.passage.label())
        assertEquals(1, first.dayNumber)
        assertEquals(6, first.totalDays)
        assertEquals("Efesios 6", (planner.suggestion(config, 5) as PlanSuggestion.Read).passage.label())
        assertEquals(PlanSuggestion.Completed, planner.suggestion(config, 6))
    }

    @Test
    fun `plan por libro sin libro valido se comporta como libre`() {
        assertEquals(PlanSuggestion.Free, planner.suggestion(ReadingPlanConfig(ReadingPlanType.BOOK, bookId = 99), 0))
        assertEquals(PlanSuggestion.Free, planner.suggestion(ReadingPlanConfig(ReadingPlanType.BOOK), 0))
    }

    @Test
    fun `biblia en un año empieza en Genesis y termina en Apocalipsis 22`() {
        val config = ReadingPlanConfig(ReadingPlanType.ONE_YEAR)
        val first = planner.suggestion(config, 0) as PlanSuggestion.Read
        assertEquals("Génesis 1-3", first.passage.label())
        val last = planner.suggestion(config, 364) as PlanSuggestion.Read
        assertEquals("Apocalipsis", last.passage.end.book.name)
        assertEquals(22, last.passage.end.chapter)
        assertEquals(PlanSuggestion.Completed, planner.suggestion(config, 365))
    }

    @Test
    fun `biblia en un año cubre cada capitulo exactamente una vez`() {
        val config = ReadingPlanConfig(ReadingPlanType.ONE_YEAR)
        var expectedNext = 0
        for (day in 0 until 365) {
            val read = planner.suggestion(config, day) as PlanSuggestion.Read
            val startIndex = globalIndex(read.passage.start)
            val endIndex = globalIndex(read.passage.end)
            assertEquals("día $day empieza donde terminó el anterior", expectedNext, startIndex)
            val size = endIndex - startIndex + 1
            assertTrue("día $day lee 3 o 4 capítulos (lee $size)", size in 3..4)
            expectedNext = endIndex + 1
        }
        assertEquals(1189, expectedNext)
    }

    @Test
    fun `una porcion que cruza libros muestra ambos nombres`() {
        // Génesis tiene 50 capítulos: alguna porción cruza a Éxodo.
        val config = ReadingPlanConfig(ReadingPlanType.ONE_YEAR)
        val crossing = (0 until 30).map { planner.suggestion(config, it) as PlanSuggestion.Read }
            .first { it.passage.start.book != it.passage.end.book }
        assertTrue(crossing.passage.label().startsWith("Génesis"))
        assertTrue(crossing.passage.label().contains(" - Éxodo"))
    }

    private fun globalIndex(ref: ChapterRef): Int =
        BibleBooks.all.takeWhile { it != ref.book }.sumOf { it.chapters } + ref.chapter - 1
}
