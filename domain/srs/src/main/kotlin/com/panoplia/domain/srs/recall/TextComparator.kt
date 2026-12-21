package com.panoplia.domain.srs.recall

import kotlin.math.min

enum class WordStatus {
    CORRECT,
    /** Palabra correcta con un error de tipeo menor (cuenta como correcta). */
    TYPO,
    /** Falta o está mal escrita. */
    MISSING,
}

data class WordCheck(val expected: String, val status: WordStatus, val written: String? = null)

data class ComparisonResult(
    /** Una entrada por palabra esperada, en orden. */
    val words: List<WordCheck>,
    /** Palabras escritas que no corresponden a ninguna esperada. */
    val extraWords: List<String>,
) {
    val correctCount: Int get() = words.count { it.status != WordStatus.MISSING }

    /** Proporción de palabras esperadas recordadas, de 0.0 a 1.0. Las palabras de más restan. */
    val accuracy: Double
        get() {
            if (words.isEmpty()) return if (extraWords.isEmpty()) 1.0 else 0.0
            val penalized = correctCount - extraWords.size * EXTRA_WORD_PENALTY
            return (penalized / words.size).coerceIn(0.0, 1.0)
        }

    val isPerfect: Boolean get() = extraWords.isEmpty() && words.all { it.status == WordStatus.CORRECT }

    private companion object {
        const val EXTRA_WORD_PENALTY = 0.5
    }
}

/**
 * Compara lo escrito de memoria con el versículo (paso 5 de la sesión de aprendizaje).
 * Alinea palabra por palabra (subsecuencia común más larga), sin distinguir mayúsculas,
 * tildes ni puntuación. Tolera un error de tipeo en palabras de 5 letras o más.
 */
object TextComparator {

    fun compare(expected: String, written: String): ComparisonResult {
        val exp = VerseTokens.words(expected)
        val wr = VerseTokens.words(written)
        val expN = exp.map(VerseTokens::normalize)
        val wrN = wr.map(VerseTokens::normalize)

        // Tabla LCS: lcs[i][j] = mejor alineación de exp[i..] con wr[j..].
        val lcs = Array(exp.size + 1) { IntArray(wr.size + 1) }
        for (i in exp.indices.reversed()) {
            for (j in wr.indices.reversed()) {
                lcs[i][j] = if (matches(expN[i], wrN[j]) != null) {
                    lcs[i + 1][j + 1] + 1
                } else {
                    maxOf(lcs[i + 1][j], lcs[i][j + 1])
                }
            }
        }

        val checks = mutableListOf<WordCheck>()
        val extra = mutableListOf<String>()
        var i = 0
        var j = 0
        while (i < exp.size && j < wr.size) {
            val status = matches(expN[i], wrN[j])
            when {
                status != null && lcs[i][j] == lcs[i + 1][j + 1] + 1 -> {
                    checks += WordCheck(exp[i], status, wr[j]); i++; j++
                }
                lcs[i + 1][j] >= lcs[i][j + 1] -> { checks += WordCheck(exp[i], WordStatus.MISSING); i++ }
                else -> { extra += wr[j]; j++ }
            }
        }
        while (i < exp.size) { checks += WordCheck(exp[i], WordStatus.MISSING); i++ }
        while (j < wr.size) { extra += wr[j]; j++ }
        return ComparisonResult(checks, extra)
    }

    private fun matches(expected: String, written: String): WordStatus? = when {
        expected == written -> WordStatus.CORRECT
        expected.length >= 5 && levenshtein(expected, written) <= 1 -> WordStatus.TYPO
        else -> null
    }

    internal fun levenshtein(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val tmp = prev; prev = curr; curr = tmp
        }
        return prev[b.length]
    }
}
