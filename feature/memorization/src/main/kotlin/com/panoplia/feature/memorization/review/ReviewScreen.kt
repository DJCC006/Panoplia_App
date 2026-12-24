package com.panoplia.feature.memorization.review

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.panoplia.core.model.Grade
import com.panoplia.core.model.RecallMode
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.feature.memorization.R
import com.panoplia.feature.memorization.common.ComparisonText
import com.panoplia.feature.memorization.common.gradeLabel
import com.panoplia.feature.memorization.common.intervalLabel
import com.panoplia.core.ui.component.PrimaryButton
import com.panoplia.core.ui.component.SecondaryButton
import com.panoplia.core.ui.component.XpProgressBar
import com.panoplia.core.ui.component.PanopliaTextField
import com.panoplia.core.ui.theme.PanopliaSpacing

@Composable
internal fun ReviewRoute(onFinish: () -> Unit, viewModel: ReviewViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReviewScreen(
        state = state,
        onAnswerChange = viewModel::onAnswerChange,
        onHint = viewModel::showHint,
        onReveal = viewModel::reveal,
        onGrade = viewModel::grade,
        onFinish = onFinish,
    )
}

@Composable
internal fun ReviewScreen(
    state: ReviewUiState,
    onAnswerChange: (String) -> Unit,
    onHint: () -> Unit,
    onReveal: () -> Unit,
    onGrade: (Grade) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PanopliaSpacing.ScreenHorizontal, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(PanopliaSpacing.BetweenCards),
    ) {
        when (state) {
            ReviewUiState.Loading -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is ReviewUiState.Summary -> SummaryContent(state, onFinish)
            is ReviewUiState.Card -> CardContent(state, onAnswerChange, onHint, onReveal, onGrade, onFinish)
        }
    }
}

@Composable
private fun CardContent(
    state: ReviewUiState.Card,
    onAnswerChange: (String) -> Unit,
    onHint: () -> Unit,
    onReveal: () -> Unit,
    onGrade: (Grade) -> Unit,
    onFinish: () -> Unit,
) {
    TextButton(onClick = onFinish) { Text(stringResource(R.string.review_exit)) }
    ScreenHeader(
        title = stringResource(R.string.review_title),
        subtitle = stringResource(R.string.review_counter, state.position, state.total),
    )
    XpProgressBar(progress = (state.position - 1).toFloat() / state.total, modifier = Modifier.fillMaxWidth())

    val verse = state.item.verse
    if (state.mode == RecallMode.REFERENCE_TO_TEXT) {
        Text(stringResource(R.string.review_prompt_text), style = MaterialTheme.typography.bodyLarge)
        InfoCard { Text(verse.reference, style = MaterialTheme.typography.headlineMedium) }
        if (!state.revealed) {
            PanopliaTextField(
                value = state.answer,
                singleLine = false,
                onValueChange = onAnswerChange,
                label = stringResource(R.string.review_answer_label),
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            state.hint?.let { Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    } else {
        Text(stringResource(R.string.review_prompt_reference), style = MaterialTheme.typography.bodyLarge)
        InfoCard { Text(verse.text, style = MaterialTheme.typography.titleLarge) }
    }

    if (!state.revealed) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.mode == RecallMode.REFERENCE_TO_TEXT && state.hint == null) {
                SecondaryButton(stringResource(R.string.review_hint), onClick = onHint, modifier = Modifier.weight(1f))
            }
            PrimaryButton(stringResource(R.string.review_reveal), onClick = onReveal, modifier = Modifier.weight(1f))
        }
        return
    }

    InfoCard(highlighted = true) {
        Text(verse.reference, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(verse.text, style = MaterialTheme.typography.bodyLarge)
    }
    state.comparison?.let { InfoCard { ComparisonText(it) } }
    Text(stringResource(R.string.review_grade_question), style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Grade.entries.forEach { grade ->
            GradeButton(
                grade = grade,
                interval = state.intervals[grade],
                enabled = !state.grading,
                onClick = { onGrade(grade) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun GradeButton(grade: Grade, interval: Int?, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val content: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(gradeLabel(grade), textAlign = TextAlign.Center, maxLines = 1)
            if (interval != null) Text(intervalLabel(interval), style = MaterialTheme.typography.labelSmall)
        }
    }
    // «Bien» es la respuesta esperada: dorada y rellena. «Otra vez» va neutra; el resto con borde dorado.
    val colors = MaterialTheme.colorScheme
    val padding = ButtonDefaults.TextButtonContentPadding
    val shape = MaterialTheme.shapes.medium
    if (grade == Grade.GOOD) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
            modifier = modifier.height(64.dp),
            contentPadding = padding,
        ) { content() }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            border = BorderStroke(1.dp, if (grade == Grade.AGAIN) colors.outline else colors.primary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = if (grade == Grade.AGAIN) colors.onSurface else colors.primary),
            modifier = modifier.height(64.dp),
            contentPadding = padding,
        ) { content() }
    }
}

@Composable
private fun SummaryContent(state: ReviewUiState.Summary, onFinish: () -> Unit) {
    if (state.total == 0) {
        ScreenHeader(title = stringResource(R.string.review_title), subtitle = stringResource(R.string.review_nothing_due))
    } else {
        ScreenHeader(
            title = stringResource(R.string.review_done_title),
            subtitle = pluralStringResource(R.plurals.review_done_count, state.total, state.total),
        )
        InfoCard(highlighted = true) {
            Grade.entries.forEach { grade ->
                val count = state.reviewed[grade] ?: 0
                if (count > 0) Text("${gradeLabel(grade)}: $count", style = MaterialTheme.typography.bodyLarge)
            }
            if (state.mastered > 0) {
                Text(pluralStringResource(R.plurals.review_mastered, state.mastered, state.mastered), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
    PrimaryButton(stringResource(R.string.memorization_action_done), onClick = onFinish, modifier = Modifier.fillMaxWidth())
}
