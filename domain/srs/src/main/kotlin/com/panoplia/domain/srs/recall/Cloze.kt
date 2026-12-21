package com.panoplia.domain.srs.recall

/** Segmento de un ejercicio de cloze: texto visible o un hueco por completar. */
sealed interface ClozeSegment {
    data class Visible(val text: String) : ClozeSegment
    data class Blank(val id: Int, val answer: String) : ClozeSegment
}

object ClozeGenerator {

    /**
     * Oculta una de cada [everyNth] palabras (4 → 25 %, 2 → 50 %). [offset] desplaza qué
     * palabras se ocultan para variar el ejercicio. Siempre oculta al menos una palabra.
     */
    fun generate(text: String, everyNth: Int, offset: Int = 0): List<ClozeSegment> {
        require(everyNth >= 1) { "everyNth debe ser >= 1" }
        val tokens = VerseTokens.tokenize(text)
        val wordCount = tokens.count { it is TextToken.Word }
        val hideAny = (0 until wordCount).any { isHidden(it, everyNth, offset) }
        var blankId = 0
        val segments = mutableListOf<ClozeSegment>()
        for (token in tokens) {
            val hidden = token is TextToken.Word &&
                (isHidden(token.index, everyNth, offset) || (!hideAny && token.index == wordCount - 1))
            if (hidden) {
                segments += ClozeSegment.Blank(blankId++, token.text)
            } else {
                val previous = segments.lastOrNull()
                if (previous is ClozeSegment.Visible) {
                    segments[segments.lastIndex] = ClozeSegment.Visible(previous.text + token.text)
                } else {
                    segments += ClozeSegment.Visible(token.text)
                }
            }
        }
        return segments
    }

    /** true si la respuesta coincide con la palabra, sin distinguir mayúsculas ni tildes. */
    fun isCorrect(answer: String, input: String): Boolean =
        VerseTokens.normalize(answer) == VerseTokens.normalize(input)

    private fun isHidden(wordIndex: Int, everyNth: Int, offset: Int): Boolean =
        Math.floorMod(wordIndex + offset, everyNth) == everyNth - 1
}

object FirstLetters {
    /** "Todo lo puedo en Cristo" → "T l p e C". Conserva la puntuación. */
    fun transform(text: String): String = VerseTokens.tokenize(text).joinToString("") { token ->
        when (token) {
            is TextToken.Word -> token.text.take(1)
            is TextToken.Separator -> token.text
        }
    }
}
