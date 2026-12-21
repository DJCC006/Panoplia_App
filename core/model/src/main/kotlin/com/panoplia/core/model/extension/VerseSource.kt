package com.panoplia.core.model.extension

/** Texto de un versículo obtenido de una fuente. */
data class VerseText(val reference: String, val text: String, val version: String)

/**
 * Fuente de texto bíblico (sección 2.3). La implementación inicial es manual: el usuario
 * escribe o pega el texto. Otra fuente (con licencia) se agrega sin tocar la memorización.
 */
interface VerseSource {
    val id: String
    suspend fun lookup(reference: String): VerseText?
}
