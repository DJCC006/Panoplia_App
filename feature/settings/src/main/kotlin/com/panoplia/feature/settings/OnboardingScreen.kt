package com.panoplia.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import com.panoplia.core.ui.component.PrimaryButton
import com.panoplia.core.ui.component.SecondaryButton
import com.panoplia.core.ui.component.PanopliaTextField
import com.panoplia.core.ui.component.RingedAvatar
import com.panoplia.core.ui.component.XpProgressBar
import com.panoplia.core.ui.theme.PanopliaSpacing
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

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
            .padding(horizontal = PanopliaSpacing.ScreenHorizontal, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (state.step != OnboardingStep.WELCOME) {
            // Avance de los pasos de configuración (sin contar la bienvenida).
            XpProgressBar(
                progress = state.step.ordinal.toFloat() / (OnboardingStep.entries.size - 1),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        when (state.step) {
            OnboardingStep.WELCOME -> {
                // Bienvenida centrada: retrato, nombre, versículo y texto en un mismo eje.
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RingedAvatar(progress = 1f, size = 160.dp)
                    Text(
                        stringResource(R.string.onboarding_welcome_title),
                        style = MaterialTheme.typography.headlineLarge,
                        modifier = Modifier.padding(top = 12.dp).semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.onboarding_welcome_verse),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        stringResource(R.string.onboarding_welcome_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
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
                    PanopliaTextField(
                        value = text,
                        onValueChange = { onRuleChange(index, it) },
                        label = stringResource(R.string.onboarding_rule_label, index + 1),
                        placeholder = stringResource(ruleExamples[index % ruleExamples.size]),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text(stringResource(R.string.onboarding_goal_next), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (state.step == OnboardingStep.RULES) {
            // El texto del último paso es largo: botones apilados a todo el ancho, el principal arriba.
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PrimaryButton(stringResource(R.string.onboarding_add_first_verse), onClick = onFinish, enabled = !state.saving, modifier = Modifier.fillMaxWidth())
                SecondaryButton(stringResource(R.string.settings_action_back), onClick = onBack, modifier = Modifier.fillMaxWidth())
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                if (state.step != OnboardingStep.WELCOME) {
                    SecondaryButton(stringResource(R.string.settings_action_back), onClick = onBack, modifier = Modifier.weight(1f))
                }
                PrimaryButton(stringResource(if (state.step == OnboardingStep.WELCOME) R.string.onboarding_start else R.string.settings_action_continue), onClick = onNext, modifier = Modifier.weight(1f))
            }
        }
    }
}

private val ruleExamples = listOf(R.string.onboarding_rule_example_1, R.string.onboarding_rule_example_2, R.string.onboarding_rule_example_3)
