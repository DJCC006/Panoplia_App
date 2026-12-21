package com.panoplia.feature.memorization.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.panoplia.core.ui.component.InfoCard
import com.panoplia.core.ui.component.ScreenHeader
import com.panoplia.core.ui.component.formatDate
import com.panoplia.domain.srs.recall.ClozeSegment
import com.panoplia.domain.srs.recall.LearningStep
import com.panoplia.feature.memorization.R
import com.panoplia.feature.memorization.common.ComparisonText
import java.time.format.FormatStyle

@Composable
internal fun LearnRoute(onFinish: () -> Unit, viewModel: LearnViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LearnScreen(
        state = state,
        onReadAloud = viewModel::onReadAloud,
        onClozeAnswer = viewModel::onClozeAnswer,
        onCheckCloze = viewModel::checkCloze,
        onRevealFirstLetters = viewModel::revealFirstLetters,
        onWrittenChange = viewModel::onWrittenChange,
        onCheckWritten = viewModel::checkWritten,
        onRetryWriting = viewModel::retryWriting,
        onNext = viewModel::next,
        onFinish = onFinish,
    )
}

@Composable
internal fun LearnScreen(
    state: LearnUiState,
    onReadAloud: () -> Unit,
    onClozeAnswer: (Int, String) -> Unit,
    onCheckCloze: () -> Unit,
    onRevealFirstLetters: () -> Unit,
    onWrittenChange: (String) -> Unit,
    onCheckWritten: () -> Unit,
    onRetryWriting: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (state) {
            LearnUiState.Loading -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            LearnUiState.NotFound -> {
                Text(stringResource(R.string.learn_not_found))
                Button(onClick = onFinish) { Text(stringResource(R.string.memorization_action_back)) }
            }
            is LearnUiState.Finished -> FinishedContent(state, onFinish)
            is LearnUiState.Step -> {
                TextButton(onClick = onFinish) { Text(stringResource(R.string.learn_exit)) }
                ScreenHeader(
                    title = state.item.verse.reference,
                    subtitle = stringResource(R.string.learn_step_counter, state.step.number, LearningStep.total, stepTitle(state.step)),
                )
                LinearProgressIndicator(
                    progress = { state.step.number.toFloat() / LearningStep.total },
                    modifier = Modifier.fillMaxWidth(),
                )
                when (state.step) {
                    LearningStep.READ_ALOUD -> ReadAloudStep(state, onReadAloud, onNext)
                    LearningStep.CLOZE_25, LearningStep.CLOZE_50 -> ClozeStep(state, onClozeAnswer, onCheckCloze, onNext)
                    LearningStep.FIRST_LETTERS -> FirstLettersStep(state, onRevealFirstLetters, onNext)
                    LearningStep.WRITE_FROM_MEMORY -> WriteStep(state, onWrittenChange, onCheckWritten, onRetryWriting, onNext)
                }
            }
        }
    }
}

@Composable
private fun stepTitle(step: LearningStep): String = stringResource(
    when (step) {
        LearningStep.READ_ALOUD -> R.string.learn_step_read
        LearningStep.CLOZE_25 -> R.string.learn_step_cloze25
        LearningStep.CLOZE_50 -> R.string.learn_step_cloze50
        LearningStep.FIRST_LETTERS -> R.string.learn_step_first_letters
        LearningStep.WRITE_FROM_MEMORY -> R.string.learn_step_write
    },
)

@Composable
private fun ReadAloudStep(state: LearnUiState.Step, onReadAloud: () -> Unit, onNext: () -> Unit) {
    Text(stringResource(R.string.learn_read_instructions), style = MaterialTheme.typography.bodyLarge)
    InfoCard {
        Text(state.item.verse.text, style = MaterialTheme.typography.headlineSmall)
        Text(state.item.verse.reference, style = MaterialTheme.typography.titleMedium)
    }
    val done = state.readCount >= state.readTarget
    Text(stringResource(R.string.learn_read_count, state.readCount, state.readTarget), style = MaterialTheme.typography.titleMedium)
    if (done) {
        Button(onClick = onNext, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.memorization_action_continue)) }
    } else {
        Button(onClick = onReadAloud, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.learn_read_done)) }
    }
}

@Composable
private fun ClozeStep(
    state: LearnUiState.Step,
    onAnswer: (Int, String) -> Unit,
    onCheck: () -> Unit,
    onNext: () -> Unit,
) {
    val cloze = state.cloze ?: return
    Text(stringResource(R.string.learn_cloze_instructions), style = MaterialTheme.typography.bodyLarge)
    val highlight = MaterialTheme.colorScheme.primary
    InfoCard {
        Text(
            buildAnnotatedString {
                cloze.segments.forEach { segment ->
                    when (segment) {
                        is ClozeSegment.Visible -> append(segment.text)
                        is ClozeSegment.Blank -> withStyle(SpanStyle(color = highlight, fontWeight = FontWeight.Bold)) {
                            append("[${segment.id + 1}]____")
                        }
                    }
                }
            },
            style = MaterialTheme.typography.titleLarge,
        )
    }
    cloze.blanks.forEach { blank ->
        val result = cloze.results?.get(blank.id)
        OutlinedTextField(
            value = cloze.answers[blank.id].orEmpty(),
            onValueChange = { onAnswer(blank.id, it) },
            label = { Text(stringResource(R.string.learn_cloze_blank, blank.id + 1)) },
            singleLine = true,
            isError = result == false,
            supportingText = when (result) {
                true -> ({ Text(stringResource(R.string.learn_cloze_correct)) })
                false -> ({ Text(stringResource(R.string.learn_cloze_answer, blank.answer)) })
                null -> null
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onCheck, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.memorization_action_check)) }
        Button(onClick = onNext, enabled = cloze.results != null, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.memorization_action_continue)) }
    }
}

@Composable
private fun FirstLettersStep(state: LearnUiState.Step, onReveal: () -> Unit, onNext: () -> Unit) {
    Text(stringResource(R.string.learn_first_letters_instructions), style = MaterialTheme.typography.bodyLarge)
    InfoCard {
        Text(state.firstLetters, style = MaterialTheme.typography.headlineSmall)
        if (state.firstLettersRevealed) {
            Text(state.item.verse.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onReveal, modifier = Modifier.weight(1f)) {
            Text(stringResource(if (state.firstLettersRevealed) R.string.learn_hide_text else R.string.learn_show_text))
        }
        Button(onClick = onNext, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.memorization_action_continue)) }
    }
}

@Composable
private fun WriteStep(
    state: LearnUiState.Step,
    onWrittenChange: (String) -> Unit,
    onCheck: () -> Unit,
    onRetry: () -> Unit,
    onNext: () -> Unit,
) {
    Text(stringResource(R.string.learn_write_instructions), style = MaterialTheme.typography.bodyLarge)
    OutlinedTextField(
        value = state.written,
        onValueChange = onWrittenChange,
        label = { Text(stringResource(R.string.learn_write_label)) },
        minLines = 4,
        enabled = state.comparison == null,
        modifier = Modifier.fillMaxWidth(),
    )
    val comparison = state.comparison
    if (comparison == null) {
        Button(onClick = onCheck, enabled = state.written.isNotBlank(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.memorization_action_check))
        }
    } else {
        InfoCard(highlighted = state.writePassed) {
            Text(
                stringResource(if (state.writePassed) R.string.learn_write_passed else R.string.learn_write_failed),
                style = MaterialTheme.typography.titleMedium,
            )
            ComparisonText(comparison)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onRetry, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.learn_write_retry)) }
            Button(onClick = onNext, enabled = !state.finishing, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.learn_finish)) }
        }
    }
}

@Composable
private fun FinishedContent(state: LearnUiState.Finished, onFinish: () -> Unit) {
    ScreenHeader(title = stringResource(R.string.learn_finished_title), subtitle = state.item.verse.reference)
    InfoCard(highlighted = true) {
        Text(state.item.verse.text, style = MaterialTheme.typography.bodyLarge)
        val next = state.nextReview
        Text(
            if (next != null) stringResource(R.string.learn_finished_next, formatDate(next, FormatStyle.LONG))
            else stringResource(R.string.learn_finished_practice),
            style = MaterialTheme.typography.titleMedium,
        )
    }
    Box(Modifier.width(1.dp))
    Button(onClick = onFinish, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(stringResource(R.string.memorization_action_done)) }
}
