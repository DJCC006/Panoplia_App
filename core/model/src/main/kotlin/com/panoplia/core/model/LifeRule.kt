package com.panoplia.core.model

/**
 * Regla de vida (sección 4, Coraza de la justicia): un compromiso breve que se revisa cada
 * noche. Quitar una regla la desactiva y conserva su historial de check-ins.
 */
data class LifeRule(
    val id: Long = 0,
    val text: String,
    val active: Boolean = true,
    /** Orden en la lista, de menor a mayor. */
    val position: Int = 0,
) {
    companion object {
        /** El spec recomienda 2 o 3; se permite algo de margen. */
        const val MAX_ACTIVE = 5
        const val TEXT_MAX_LENGTH = 80
    }
}
