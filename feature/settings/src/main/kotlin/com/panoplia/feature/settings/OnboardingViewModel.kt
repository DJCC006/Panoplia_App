package com.panoplia.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.panoplia.core.common.TimeProvider
import com.panoplia.core.common.weekStart
import com.panoplia.core.model.LifeRule
import com.panoplia.core.model.ReadingPlanConfig
import com.panoplia.core.model.ReadingPlanType
import com.panoplia.core.model.repository.LifeRuleRepository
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

enum class OnboardingStep { WELCOME, PLAN, GOAL, RULES }

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val plan: ReadingPlanConfig = ReadingPlanConfig(),
    val weeklyGoal: Int = 2,
    /** Hasta tres reglas de vida; las vacías se ignoran. */
    val rules: List<String> = List(ONBOARDING_RULE_SLOTS) { "" },
    val saving: Boolean = false,
    val finished: Boolean = false,
)

const val ONBOARDING_RULE_SLOTS = 3

/**
 * Primera vez (sección 9): plan de lectura, meta semanal y 2-3 reglas de vida (opcionales).
 * Después, :app lleva al usuario a añadir su primer versículo y hacer su sesión de aprendizaje.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val weeklyGoalRepository: WeeklyGoalRepository,
    private val lifeRuleRepository: LifeRuleRepository,
    private val policy: NewVersePolicy,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val today get() = timeProvider.today()
    private val _state = MutableStateFlow(OnboardingUiState(plan = ReadingPlanConfig(startDate = today)))
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    fun selectPlanType(type: ReadingPlanType) = _state.update { it.copy(plan = PlanRules.withType(it.plan, type, today)) }
    fun selectBook(bookId: Int) = _state.update { it.copy(plan = PlanRules.withBook(it.plan, bookId, today)) }
    fun setWeeklyGoal(goal: Int) = _state.update { it.copy(weeklyGoal = policy.clampGoal(goal)) }
    fun setRule(index: Int, text: String) = _state.update { s ->
        if (index !in s.rules.indices) s else s.copy(rules = s.rules.toMutableList().also { it[index] = text.take(LifeRule.TEXT_MAX_LENGTH) })
    }

    fun next() = _state.update { s ->
        when (s.step) {
            OnboardingStep.WELCOME -> s.copy(step = OnboardingStep.PLAN)
            OnboardingStep.PLAN -> s.copy(step = OnboardingStep.GOAL)
            OnboardingStep.GOAL -> s.copy(step = OnboardingStep.RULES)
            OnboardingStep.RULES -> s
        }
    }

    fun back() = _state.update { s ->
        when (s.step) {
            OnboardingStep.WELCOME -> s
            OnboardingStep.PLAN -> s.copy(step = OnboardingStep.WELCOME)
            OnboardingStep.GOAL -> s.copy(step = OnboardingStep.PLAN)
            OnboardingStep.RULES -> s.copy(step = OnboardingStep.GOAL)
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
            current.rules.map { it.trim() }.filter { it.isNotEmpty() }.forEach { lifeRuleRepository.saveRule(LifeRule(text = it)) }
            _state.update { it.copy(saving = false, finished = true) }
        }
    }
}
