package com.panoplia.domain.srs.recall

import java.text.Normalizer

/** Fragmento del texto de un versículo: una palabra o lo que hay entre palabras. */
sealed interface TextToken {
    val text: String

    /** [index] es la posición entre las palabras (0, 1, 2…), sin contar separadores. */
    data class Word(override val text: String, val index: Int) : TextToken
    data class Separator(override val text: String) : TextToken
}

object VerseTokens {
    private val wordRegex = Regex("""[\p{L}\p{N}]+(?:['’][\p{L}\p{N}]+)*""")
    private val diacritics = Regex("""\p{Mn}+""")

    fun tokenize(text: String): List<TextToken> {
        val tokens = mutableListOf<TextToken>()
        var last = 0
        var wordIndex = 0
        for (match in wordRegex.findAll(text)) {
            if (match.range.first > last) tokens += TextToken.Separator(text.substring(last, match.range.first))
            tokens += TextToken.Word(match.value, wordIndex++)
            last = match.range.last + 1
        }
        if (last < text.length) tokens += TextToken.Separator(text.substring(last))
        return tokens
    }

    fun words(text: String): List<String> = wordRegex.findAll(text).map { it.value }.toList()

    /** Minúsculas y sin tildes: "Señor," y "senor" se consideran la misma palabra. */
    fun normalize(word: String): String =
        diacritics.replace(Normalizer.normalize(word.trim().lowercase(), Normalizer.Form.NFD), "")
            .replace("’", "'")
}
