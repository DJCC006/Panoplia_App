package com.panoplia.core.model.extension

import kotlinx.coroutines.flow.Flow

/** Estado del bloqueo matutino: Idle → Locked → Unlocked (sección 8.2). */
enum class LockState { IDLE, LOCKED, UNLOCKED }

/**
 * Frontera con :platform:blocker. Las features usan esta interfaz; solo :app conoce
 * la implementación concreta basada en el servicio de accesibilidad.
 */
interface BlockerController {
    val state: Flow<LockState>
    suspend fun reevaluate()
}
