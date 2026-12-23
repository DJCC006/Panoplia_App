package com.panoplia.domain.monkmode

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.BlockAttempt
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.FocusSession
import com.panoplia.core.model.SiteRule
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.extension.CircuitStep
import com.panoplia.core.model.repository.MonkModeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

internal class FakeClock(start: LocalDateTime) : TimeProvider {
    val now = MutableStateFlow(start)
    override fun now(): Instant = now.value.atZone(zone()).toInstant()
    override fun today(): LocalDate = now.value.toLocalDate()
    override fun zone(): ZoneId = ZoneId.of("UTC")
    override fun observeToday(): Flow<LocalDate> = now.map { it.toLocalDate() }.distinctUntilChanged()
    override fun observeMinute(): Flow<LocalDateTime> = now
}

internal class FakeStep(override val id: String, override val order: Int) : CircuitStep {
    val done = MutableStateFlow(false)
    override fun isCompleted(): Flow<Boolean> = done
}

internal class FakeRepository(private val config: MonkModeConfig) : MonkModeRepository {
    private val exits = MutableStateFlow<Set<LocalDate>>(emptySet())
    val rules = MutableStateFlow<List<BlockRule>>(emptyList())
    val sites = MutableStateFlow<List<SiteRule>>(emptyList())
    val focus = MutableStateFlow<FocusSession?>(null)
    val attempts = MutableStateFlow<List<BlockAttempt>>(emptyList())
    override fun observeConfig(): Flow<MonkModeConfig> = flowOf(config)
    override suspend fun updateConfig(transform: (MonkModeConfig) -> MonkModeConfig) = Unit
    override fun observeRules(): Flow<List<BlockRule>> = rules
    override suspend fun saveRule(rule: BlockRule) { rules.value += rule }
    override suspend fun deleteRule(id: Long) = Unit
    override fun observeEmergencyExit(date: LocalDate): Flow<Boolean> = exits.map { date in it }
    override suspend fun registerEmergencyExit(date: LocalDate, atEpochMillis: Long) { exits.value += date }
    override fun observeSiteRules(): Flow<List<SiteRule>> = sites
    override suspend fun saveSiteRule(rule: SiteRule) { sites.value += rule }
    override suspend fun deleteSiteRule(id: Long) = Unit
    override fun observeFocusSession(): Flow<FocusSession?> = focus
    override suspend fun startFocusSession(session: FocusSession) { focus.value = session }
    override suspend fun recordAttempt(attempt: BlockAttempt) { attempts.value += attempt }
    override fun observeAttempts(from: LocalDate, to: LocalDate): Flow<List<BlockAttempt>> = attempts.map { list -> list.filter { it.date in from..to } }
}
