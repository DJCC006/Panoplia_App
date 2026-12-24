package com.panoplia.feature.memorization.common

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import com.panoplia.domain.srs.recall.ComparisonResult
import com.panoplia.domain.srs.recall.WordStatus
import com.panoplia.feature.memorization.R
import kotlin.math.roundToInt

/** Muestra el versículo marcando palabras faltantes (tachadas en rojo) y con error de tipeo. */
@Composable
internal fun ComparisonText(result: ComparisonResult, modifier: Modifier = Modifier) {
    val error = MaterialTheme.colorScheme.error
    val typo = MaterialTheme.colorScheme.tertiary
    Column(modifier) {
        Text(
            text = stringResource(R.string.comparison_accuracy, (result.accuracy * 100).roundToInt()),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = buildAnnotatedString {
                result.words.forEachIndexed { index, check ->
                    if (index > 0) append(" ")
                    when (check.status) {
                        WordStatus.CORRECT -> append(check.expected)
                        WordStatus.TYPO -> withStyle(SpanStyle(color = typo, textDecoration = TextDecoration.Underline)) {
                            append(check.expected)
                        }
                        WordStatus.MISSING -> withStyle(SpanStyle(color = error, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.LineThrough)) {
                            append(check.expected)
                        }
                    }
                }
            },
            style = MaterialTheme.typography.bodyLarge,
        )
        if (result.extraWords.isNotEmpty()) {
            Text(
                text = stringResource(R.string.comparison_extra_words, result.extraWords.joinToString(" ")),
                style = MaterialTheme.typography.bodyMedium,
                color = error,
            )
        }
        Text(
            text = stringResource(R.string.comparison_legend),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
