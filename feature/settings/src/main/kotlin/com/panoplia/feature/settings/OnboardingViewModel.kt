package com.panoplia.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.weekStart
import com.panoplia.core.model.ReadingPlanConfig
import com.panoplia.core.model.ReadingPlanType
import com.panoplia.core.model.repository.SettingsRepository
import com.panoplia.core.model.repository.WeeklyGoalRepository
import com.panoplia.domain.srs.NewVersePolicy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class OnboardingStep { WELCOME, PLAN, GOAL }

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val plan: ReadingPlanConfig = ReadingPlanConfig(),
    val weeklyGoal: Int = 2,
    val saving: Boolean = false,
    val finished: Boolean = false,
)

/**
 * Primera vez (sección 9): plan de lectura y meta semanal. Después, :app lleva al usuario a
 * añadir su primer versículo y hacer su sesión de aprendizaje. Las reglas de vida llegan en la Fase 2.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val weeklyGoalRepository: WeeklyGoalRepository,
    private val policy: NewVersePolicy,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val today get() = timeProvider.today()
    private val _state = MutableStateFlow(OnboardingUiState(plan = ReadingPlanConfig(startDate = today)))
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    fun selectPlanType(type: ReadingPlanType) = _state.update { it.copy(plan = PlanRules.withType(it.plan, type, today)) }
    fun selectBook(bookId: Int) = _state.update { it.copy(plan = PlanRules.withBook(it.plan, bookId, today)) }
    fun setWeeklyGoal(goal: Int) = _state.update { it.copy(weeklyGoal = policy.clampGoal(goal)) }

    fun next() = _state.update { s ->
        when (s.step) {
            OnboardingStep.WELCOME -> s.copy(step = OnboardingStep.PLAN)
            OnboardingStep.PLAN -> s.copy(step = OnboardingStep.GOAL)
            OnboardingStep.GOAL -> s
        }
    }

    fun back() = _state.update { s ->
        when (s.step) {
            OnboardingStep.WELCOME -> s
            OnboardingStep.PLAN -> s.copy(step = OnboardingStep.WELCOME)
            OnboardingStep.GOAL -> s.copy(step = OnboardingStep.PLAN)
        }
    }

    fun finish() {
        val current = _state.value
        if (current.saving || current.finished) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            settingsRepository.update {
                it.copy(
                    readingPlan = current.plan.copy(startDate = today),
                    weeklyGoalDefault = current.weeklyGoal,
                    onboardingCompleted = true,
                )
            }
            weeklyGoalRepository.setTarget(today.weekStart(), current.weeklyGoal)
            _state.update { it.copy(saving = false, finished = true) }
        }
    }
}
