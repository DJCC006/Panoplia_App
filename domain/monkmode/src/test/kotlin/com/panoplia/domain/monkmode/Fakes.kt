package com.panoplia.domain.monkmode

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.BlockRule
import com.panoplia.core.model.MonkModeConfig
import com.panoplia.core.model.extension.CircuitStep
import com.panoplia.core.model.repository.MonkModeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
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
    override fun observeConfig(): Flow<MonkModeConfig> = flowOf(config)
    override suspend fun updateConfig(transform: (MonkModeConfig) -> MonkModeConfig) = Unit
    override fun observeRules(): Flow<List<BlockRule>> = emptyFlow()
    override suspend fun saveRule(rule: BlockRule) = Unit
    override suspend fun deleteRule(id: Long) = Unit
    override fun observeEmergencyExit(date: LocalDate): Flow<Boolean> = exits.map { date in it }
    override suspend fun registerEmergencyExit(date: LocalDate, atEpochMillis: Long) { exits.value += date }
}
