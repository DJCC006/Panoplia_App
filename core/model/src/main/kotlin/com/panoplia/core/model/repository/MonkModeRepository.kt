package com.panoplia.core.model.repository

import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.MonkModeConfig
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface MonkModeRepository {
    fun observeConfig(): Flow<MonkModeConfig>
    suspend fun updateConfig(transform: (MonkModeConfig) -> MonkModeConfig)

    fun observeRules(): Flow<List<BlockRule>>
    /** Crea la regla si su id es 0; si no, la reemplaza. */
    suspend fun saveRule(rule: BlockRule)
    suspend fun deleteRule(id: Long)

    /** Salida de emergencia usada ese día: libera el teléfono y ese día no da bonus. */
    fun observeEmergencyExit(date: LocalDate): Flow<Boolean>
    suspend fun registerEmergencyExit(date: LocalDate, atEpochMillis: Long)
}
