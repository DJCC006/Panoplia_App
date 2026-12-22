package com.panoplia.core.model.extension

import kotlinx.coroutines.flow.Flow

/**
 * Paso del circuito diario (sección 2.3). El Modo Monje solo conoce esta interfaz:
 * cada feature registra su paso (con Hilt multibinding en :app) y agregar un paso
 * nuevo no modifica el Modo Monje.
 */
interface CircuitStep {
    val id: String
    /** Posición en el circuito, de menor a mayor. */
    val order: Int
    fun isCompleted(): Flow<Boolean>
}
