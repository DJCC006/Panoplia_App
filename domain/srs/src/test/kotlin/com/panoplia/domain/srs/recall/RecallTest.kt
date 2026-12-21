package com.panoplia.domain.srs.recall

import com.panoplia.core.model.Card
import com.panoplia.core.model.RecallMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecallTest {

    private val verse = "Todo lo puedo en Cristo que me fortalece."

    // --- Tokens ---

    @Test
    fun `tokeniza palabras y separadores sin perder texto`() {
        val tokens = VerseTokens.tokenize("Jehová es mi pastor; nada me faltará.")
        assertEquals("Jehová es mi pastor; nada me faltará.", tokens.joinToString("") { it.text })
        assertEquals(7, tokens.count { it is TextToken.Word })
        assertEquals(TextToken.Separator("; "), tokens[7])
    }

    @Test
    fun `normaliza mayusculas y tildes`() {
        assertEquals("jehova", VerseTokens.normalize("Jehová"))
        assertEquals("senor", VerseTokens.normalize("Señor"))
    }

    // --- Cloze ---

    @Test
    fun `cloze 25 oculta una de cada cuatro palabras`() {
        val blanks = ClozeGenerator.generate(verse, everyNth = 4).filterIsInstance<ClozeSegment.Blank>()
        assertEquals(listOf("en", "fortalece"), blanks.map { it.answer })
    }

    @Test
    fun `cloze 50 oculta la mitad`() {
        val blanks = ClozeGenerator.generate(verse, everyNth = 2).filterIsInstance<ClozeSegment.Blank>()
        assertEquals(listOf("lo", "en", "que", "fortalece"), blanks.map { it.answer })
    }

    @Test
    fun `cloze conserva el texto visible y la puntuacion`() {
        val segments = ClozeGenerator.generate(verse, everyNth = 4)
        val rebuilt = segments.joinToString("") {
            when (it) {
                is ClozeSegment.Visible -> it.text
                is ClozeSegment.Blank -> it.answer
            }
        }
        assertEquals(verse, rebuilt)
        assertEquals(ClozeSegment.Visible("Todo lo puedo "), segments.first())
    }

    @Test
    fun `cloze siempre oculta al menos una palabra`() {
        val blanks = ClozeGenerator.generate("Orad.", everyNth = 4).filterIsInstance<ClozeSegment.Blank>()
        assertEquals(listOf("Orad"), blanks.map { it.answer })
    }

    @Test
    fun `el desplazamiento cambia las palabras ocultas`() {
        val blanks = ClozeGenerator.generate(verse, everyNth = 4, offset = 1).filterIsInstance<ClozeSegment.Blank>()
        assertEquals(listOf("puedo", "me"), blanks.map { it.answer })
    }

    @Test
    fun `la respuesta del cloze ignora mayusculas y tildes`() {
        assertTrue(ClozeGenerator.isCorrect("Jehová", " jehova "))
        assertFalse(ClozeGenerator.isCorrect("Jehová", "Dios"))
    }

    // --- Primeras letras ---

    @Test
    fun `primeras letras conserva la puntuacion`() {
        assertEquals("T l p e C q m f.", FirstLetters.transform(verse))
        assertEquals("J e m p; n m f.", FirstLetters.transform("Jehová es mi pastor; nada me faltará."))
    }

    // --- Comparación ---

    @Test
    fun `texto identico es perfecto aunque cambien mayusculas tildes y puntuacion`() {
        val result = TextComparator.compare(verse, "todo lo puedo en cristo que me fortalece")
        assertTrue(result.isPerfect)
        assertEquals(1.0, result.accuracy, 1e-9)
    }

    @Test
    fun `marca palabras faltantes`() {
        val result = TextComparator.compare(verse, "Todo lo puedo en Cristo")
        assertEquals(listOf("que", "me", "fortalece"), result.words.filter { it.status == WordStatus.MISSING }.map { it.expected })
        assertEquals(5.0 / 8.0, result.accuracy, 1e-9)
    }

    @Test
    fun `una palabra cambiada falta y sobra`() {
        val result = TextComparator.compare(verse, "Todo lo hago en Cristo que me fortalece")
        assertEquals(listOf("puedo"), result.words.filter { it.status == WordStatus.MISSING }.map { it.expected })
        assertEquals(listOf("hago"), result.extraWords)
        assertFalse(result.isPerfect)
    }

    @Test
    fun `tolera un error de tipeo en palabras largas`() {
        val result = TextComparator.compare(verse, "Todo lo puedo en Cristo que me fortalce")
        val last = result.words.last()
        assertEquals(WordStatus.TYPO, last.status)
        assertEquals(1.0, result.accuracy, 1e-9)
        assertFalse(result.isPerfect)
    }

    @Test
    fun `no tolera errores en palabras cortas`() {
        val result = TextComparator.compare("Dios es amor", "Dios es amar")
        assertEquals(WordStatus.MISSING, result.words.last().status)
    }

    @Test
    fun `palabras de mas reducen la precision`() {
        val result = TextComparator.compare("Dios es amor", "Dios es muy amor")
        assertEquals(listOf("muy"), result.extraWords)
        assertEquals((3 - 0.5) / 3, result.accuracy, 1e-9)
    }

    @Test
    fun `texto vacio tiene precision cero`() {
        assertEquals(0.0, TextComparator.compare(verse, "").accuracy, 1e-9)
    }

    @Test
    fun `levenshtein basico`() {
        assertEquals(0, TextComparator.levenshtein("amor", "amor"))
        assertEquals(1, TextComparator.levenshtein("amor", "amar"))
        assertEquals(3, TextComparator.levenshtein("", "abc"))
    }

    // --- Sesión y modo de repaso ---

    @Test
    fun `los pasos de aprendizaje siguen el orden del spec`() {
        assertEquals(5, LearningStep.total)
        assertEquals(LearningStep.CLOZE_25, LearningStep.READ_ALOUD.next)
        assertEquals(null, LearningStep.WRITE_FROM_MEMORY.next)
    }

    @Test
    fun `el modo inverso solo aparece tras dos repasos y una de cada tres veces`() {
        assertEquals(RecallMode.REFERENCE_TO_TEXT, RecallModePicker.pick(Card(id = 3, verseId = 1, repetitions = 0)))
        val modes = (2..7).map { RecallModePicker.pick(Card(id = 1, verseId = 1, repetitions = it)) }
        assertEquals(2, modes.count { it == RecallMode.TEXT_TO_REFERENCE })
    }
}
