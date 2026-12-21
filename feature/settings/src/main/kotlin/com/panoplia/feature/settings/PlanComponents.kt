package com.panoplia.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.panoplia.core.model.ReadingPlanConfig
import com.panoplia.core.model.ReadingPlanType
import com.panoplia.domain.reading.BibleBooks

/** Elección del plan de lectura: libre, por libro (con selector) o Biblia en un año. */
@Composable
internal fun PlanPicker(
    plan: ReadingPlanConfig,
    onSelectType: (ReadingPlanType) -> Unit,
    onSelectBook: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.selectableGroup()) {
        ReadingPlanType.entries.forEach { type ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(selected = plan.type == type, onClick = { onSelectType(type) }, role = Role.RadioButton)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = plan.type == type, onClick = null)
                Column(Modifier.padding(start = 12.dp)) {
                    Text(planTitle(type), style = MaterialTheme.typography.bodyLarge)
                    Text(planDescription(type), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (plan.type == ReadingPlanType.BOOK) {
            BookSelector(selectedId = plan.bookId ?: PlanRules.DEFAULT_BOOK_ID, onSelect = onSelectBook, modifier = Modifier.padding(start = 48.dp, top = 4.dp))
        }
    }
}

@Composable
private fun BookSelector(selectedId: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    val selected = BibleBooks.byId(selectedId)
    Box(modifier) {
        OutlinedButton(onClick = { expanded = true }) {
            Text(stringResource(R.string.plan_book_selected, selected?.name.orEmpty(), selected?.chapters ?: 0))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            BibleBooks.all.forEach { book ->
                DropdownMenuItem(
                    text = { Text(book.name) },
                    onClick = {
                        onSelect(book.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun planTitle(type: ReadingPlanType): String = stringResource(
    when (type) {
        ReadingPlanType.FREE -> R.string.plan_free
        ReadingPlanType.BOOK -> R.string.plan_book
        ReadingPlanType.ONE_YEAR -> R.string.plan_one_year
    },
)

@Composable
private fun planDescription(type: ReadingPlanType): String = stringResource(
    when (type) {
        ReadingPlanType.FREE -> R.string.plan_free_description
        ReadingPlanType.BOOK -> R.string.plan_book_description
        ReadingPlanType.ONE_YEAR -> R.string.plan_one_year_description
    },
)

/** Meta semanal de 1 a 5 con botones − y +. */
@Composable
internal fun GoalStepper(goal: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier, min: Int = 1, max: Int = 5) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        FilledTonalButton(onClick = { onChange(goal - 1) }, enabled = goal > min) { Text("−") }
        Text(goal.toString(), style = MaterialTheme.typography.headlineMedium)
        FilledTonalButton(onClick = { onChange(goal + 1) }, enabled = goal < max) { Text("+") }
        Text(stringResource(R.string.goal_unit), style = MaterialTheme.typography.bodyLarge)
    }
}
