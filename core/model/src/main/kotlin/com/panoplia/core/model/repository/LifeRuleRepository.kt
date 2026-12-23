package com.panoplia.core.model.repository

import com.panoplia.core.model.LifeRule
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface LifeRuleRepository {
    /** Reglas activas, en su orden. */
    fun observeActiveRules(): Flow<List<LifeRule>>

    /** Crea o actualiza; devuelve el id. */
    suspend fun saveRule(rule: LifeRule): Long

    /** Desactiva la regla; sus check-ins se conservan. */
    suspend fun deactivateRule(id: Long)

    /** Check-in del día: id de regla → si se cumplió. Vacío si aún no se hizo. */
    fun observeChecks(date: LocalDate): Flow<Map<Long, Boolean>>

    /** Guarda el check-in del día (reemplaza el anterior de esas reglas). */
    suspend fun saveChecks(date: LocalDate, checks: Map<Long, Boolean>)
}
