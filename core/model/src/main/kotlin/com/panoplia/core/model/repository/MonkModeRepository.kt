package com.panoplia.core.model.repository

import com.panoplia.core.model.BlockAttempt
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.FocusSession
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.SiteRule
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

    fun observeSiteRules(): Flow<List<SiteRule>>
    /** Crea la regla si su id es 0; si no, la reemplaza. */
    suspend fun saveSiteRule(rule: SiteRule)
    suspend fun deleteSiteRule(id: Long)

    /** La sesión de enfoque más reciente (puede haber terminado), o null. */
    fun observeFocusSession(): Flow<FocusSession?>
    suspend fun startFocusSession(session: FocusSession)

    suspend fun recordAttempt(attempt: BlockAttempt)
    /** Intentos entre [from] y [to], ambos incluidos, del más reciente al más antiguo. */
    fun observeAttempts(from: LocalDate, to: LocalDate): Flow<List<BlockAttempt>>
}
