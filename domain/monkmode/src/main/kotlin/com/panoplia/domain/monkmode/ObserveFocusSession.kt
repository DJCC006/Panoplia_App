package com.panoplia.domain.monkmode

import com.panoplia.core.common.TimeProvider
import com.panoplia.core.model.FocusSession
import com.panoplia.core.model.repository.MonkModeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import java.time.Duration
import javax.inject.Inject

/** La sesión de enfoque en curso, o null. Se recalcula cada minuto: no se guarda un estado "activa". */
class ObserveFocusSession @Inject constructor(
    private val repository: MonkModeRepository,
    private val timeProvider: TimeProvider,
) {
    operator fun invoke(): Flow<FocusSession?> =
        combine(repository.observeFocusSession(), timeProvider.observeMinute()) { session, _ ->
            session?.takeIf { it.isActive(timeProvider.now()) }
        }.distinctUntilChanged()

    /** Empieza una sesión si no hay otra en curso. Devuelve false si ya había una. */
    suspend fun start(minutes: Int): Boolean {
        require(minutes in DURATIONS_MINUTES) { "Duración no permitida: $minutes" }
        val now = timeProvider.now()
        val current = repository.observeFocusSession().first()
        if (current?.isActive(now) == true) return false
        repository.startFocusSession(FocusSession(startedAt = now, endsAt = now.plus(Duration.ofMinutes(minutes.toLong()))))
        return true
    }

    companion object {
        val DURATIONS_MINUTES = listOf(25, 50, 90, 120)
    }
}
