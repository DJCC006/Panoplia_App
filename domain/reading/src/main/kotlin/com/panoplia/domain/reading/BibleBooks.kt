package com.panoplia.domain.reading

/**
 * Libro bíblico (canon protestante de 66 libros). Los nombres son datos de referencia,
 * no texto bíblico, así que no tienen restricciones de licencia.
 */
data class BibleBook(val id: Int, val name: String, val chapters: Int)

object BibleBooks {
    val all: List<BibleBook> = listOf(
        "Génesis" to 50, "Éxodo" to 40, "Levítico" to 27, "Números" to 36, "Deuteronomio" to 34,
        "Josué" to 24, "Jueces" to 21, "Rut" to 4, "1 Samuel" to 31, "2 Samuel" to 24,
        "1 Reyes" to 22, "2 Reyes" to 25, "1 Crónicas" to 29, "2 Crónicas" to 36, "Esdras" to 10,
        "Nehemías" to 13, "Ester" to 10, "Job" to 42, "Salmos" to 150, "Proverbios" to 31,
        "Eclesiastés" to 12, "Cantares" to 8, "Isaías" to 66, "Jeremías" to 52, "Lamentaciones" to 5,
        "Ezequiel" to 48, "Daniel" to 12, "Oseas" to 14, "Joel" to 3, "Amós" to 9,
        "Abdías" to 1, "Jonás" to 4, "Miqueas" to 7, "Nahúm" to 3, "Habacuc" to 3,
        "Sofonías" to 3, "Hageo" to 2, "Zacarías" to 14, "Malaquías" to 4,
        "Mateo" to 28, "Marcos" to 16, "Lucas" to 24, "Juan" to 21, "Hechos" to 28,
        "Romanos" to 16, "1 Corintios" to 16, "2 Corintios" to 13, "Gálatas" to 6, "Efesios" to 6,
        "Filipenses" to 4, "Colosenses" to 4, "1 Tesalonicenses" to 5, "2 Tesalonicenses" to 3,
        "1 Timoteo" to 6, "2 Timoteo" to 4, "Tito" to 3, "Filemón" to 1, "Hebreos" to 13,
        "Santiago" to 5, "1 Pedro" to 5, "2 Pedro" to 3, "1 Juan" to 5, "2 Juan" to 1,
        "3 Juan" to 1, "Judas" to 1, "Apocalipsis" to 22,
    ).mapIndexed { index, (name, chapters) -> BibleBook(id = index + 1, name = name, chapters = chapters) }

    val totalChapters: Int = all.sumOf { it.chapters }

    fun byId(id: Int): BibleBook? = all.getOrNull(id - 1)

    /** Capítulo en orden canónico, de 0 a [totalChapters] - 1. */
    internal fun chapterAt(globalIndex: Int): ChapterRef {
        require(globalIndex in 0 until totalChapters) { "Índice de capítulo fuera de rango: $globalIndex" }
        var remaining = globalIndex
        for (book in all) {
            if (remaining < book.chapters) return ChapterRef(book, remaining + 1)
            remaining -= book.chapters
        }
        error("inalcanzable")
    }
}

data class ChapterRef(val book: BibleBook, val chapter: Int)
