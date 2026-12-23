package com.panoplia.domain.monkmode

/** Dominios de sitios web: normalizar lo que escribe el usuario y reconocer la barra de direcciones. */
object SiteMatcher {
    private val HOST = Regex("^[a-z0-9-]+(\\.[a-z0-9-]+)+$")

    /** "https://www.YouTube.com/watch?v=1" → "youtube.com". null si no parece un dominio. */
    fun normalizeDomain(input: String): String? = hostOf(input)

    /**
     * Dominio de lo que muestra la barra de direcciones ("m.youtube.com/feed", "https://…").
     * null si es una búsqueda u otra cosa que no es una dirección.
     */
    fun hostFromAddress(address: String): String? = hostOf(address)

    /** "m.youtube.com" coincide con "youtube.com"; "notyoutube.com" no. */
    fun matches(host: String, domain: String): Boolean = host == domain || host.endsWith(".$domain")

    private fun hostOf(text: String): String? {
        var value = text.trim().lowercase()
        if (value.isEmpty() || value.any { it.isWhitespace() }) return null
        value = value.substringAfter("://")
        value = value.takeWhile { it != '/' && it != '?' && it != '#' }
        value = value.substringAfterLast('@').substringBefore(':')
        value = value.removePrefix("www.").trimEnd('.')
        return value.takeIf { HOST.matches(it) }
    }
}
