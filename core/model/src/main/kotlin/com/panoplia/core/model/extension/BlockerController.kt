package com.panoplia.core.model.extension

/** Estado del bloqueo matutino: Idle → Locked → Unlocked (sección 8.2). */
enum class LockState { IDLE, LOCKED, UNLOCKED }

/** App instalada que el usuario puede elegir para permitir o bloquear. */
data class InstalledApp(val packageName: String, val name: String)

/**
 * Frontera con :platform:blocker. Las features usan esta interfaz; solo :app conoce
 * la implementación concreta basada en el servicio de accesibilidad. El estado del bloqueo
 * no se pide aquí: se calcula en :domain:monkmode a partir de la hora, el circuito y los ajustes.
 */
interface BlockerController {
    /** Si el usuario activó el servicio de accesibilidad. Sin él no se bloquea nada. */
    fun isServiceEnabled(): Boolean

    /** Apps con icono, sin Panoplia ni las esenciales (que nunca se bloquean), por nombre. */
    suspend fun installedApps(): List<InstalledApp>
}
