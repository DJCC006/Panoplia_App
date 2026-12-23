package com.panoplia.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.panoplia.core.model.ReadingPlanType
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.ScreenHeader

@Composable
fun OnboardingRoute(onFinished: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.finished) { if (state.finished) onFinished() }
    OnboardingScreen(
        state = state,
        onSelectPlanType = viewModel::selectPlanType,
        onSelectBook = viewModel::selectBook,
        onGoalChange = viewModel::setWeeklyGoal,
        onRuleChange = viewModel::setRule,
        onNext = viewModel::next,
        onBack = viewModel::back,
        onFinish = viewModel::finish,
    )
}

@Composable
internal fun OnboardingScreen(
    state: OnboardingUiState,
    onSelectPlanType: (ReadingPlanType) -> Unit,
    onSelectBook: (Int) -> Unit,
    onGoalChange: (Int) -> Unit,
    onRuleChange: (Int, String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        when (state.step) {
            OnboardingStep.WELCOME -> {
                ScreenHeader(title = stringResource(R.string.onboarding_welcome_title), subtitle = stringResource(R.string.onboarding_welcome_verse))
                Text(stringResource(R.string.onboarding_welcome_body), style = MaterialTheme.typography.bodyLarge)
            }
            OnboardingStep.PLAN -> {
                ScreenHeader(title = stringResource(R.string.onboarding_plan_title), subtitle = stringResource(R.string.onboarding_plan_body))
                InfoCard { PlanPicker(state.plan, onSelectPlanType, onSelectBook) }
            }
            OnboardingStep.GOAL -> {
                ScreenHeader(title = stringResource(R.string.onboarding_goal_title), subtitle = stringResource(R.string.onboarding_goal_body))
                InfoCard { GoalStepper(goal = state.weeklyGoal, onChange = onGoalChange) }
            }
            OnboardingStep.RULES -> {
                ScreenHeader(title = stringResource(R.string.onboarding_rules_title), subtitle = stringResource(R.string.onboarding_rules_body))
                state.rules.forEachIndexed { index, text ->
                    OutlinedTextField(
                        value = text,
                        onValueChange = { onRuleChange(index, it) },
                        label = { Text(stringResource(R.string.onboarding_rule_label, index + 1)) },
                        placeholder = { Text(stringResource(ruleExamples[index % ruleExamples.size])) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text(stringResource(R.string.onboarding_goal_next), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            if (state.step != OnboardingStep.WELCOME) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f).height(52.dp)) { Text(stringResource(R.string.settings_action_back)) }
            }
            if (state.step == OnboardingStep.RULES) {
                Button(onClick = onFinish, enabled = !state.saving, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text(stringResource(R.string.onboarding_add_first_verse))
                }
            } else {
                Button(onClick = onNext, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text(stringResource(if (state.step == OnboardingStep.WELCOME) R.string.onboarding_start else R.string.settings_action_continue))
                }
            }
        }
    }
}

private val ruleExamples = listOf(R.string.onboarding_rule_example_1, R.string.onboarding_rule_example_2, R.string.onboarding_rule_example_3)
