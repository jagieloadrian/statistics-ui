package com.anjo.statisticsui.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.Dashboard
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.DimensionValue
import com.anjo.statisticsui.model.Variable
import com.anjo.statisticsui.model.VariableValue
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.Field
import com.anjo.statisticsui.ui.common.Picker
import com.anjo.statisticsui.ui.common.PickerBox
import com.anjo.statisticsui.ui.theme.SPACE_8

private val RESOLUTION_WIDTH = 216.dp
private val DIMENSION_WIDTH = 320.dp
private val OPTION_HEIGHT = 56.dp
private val OPTIONS_HEIGHT = 336.dp

@Composable
fun VariableBar(
    dashboard: Dashboard,
    values: Map<String, VariableValue>,
    datasets: Map<String, Dataset>,
    onChange: (String, VariableValue) -> Unit,
) {
    if (dashboard.variables.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(SPACE_8), verticalArrangement = Arrangement.spacedBy(SPACE_8)) {
        dashboard.variables.forEach { variable ->
            val selected = values[variable.name].orEmpty()
            when (variable.type) {
                "dimension" -> {
                    DimensionPicker(
                        variable,
                        datasets[variable.dataset].labelOf(variable.dimension ?: variable.name),
                        selected,
                    ) { onChange(variable.name, it) }
                }

                "bucket" -> {
                    Picker(
                        strings.resolution,
                        selected.firstOrNull().orEmpty(),
                        variable.options,
                        Modifier.width(RESOLUTION_WIDTH),
                        text = ::bucketText,
                    ) { onChange(variable.name, listOf(it)) }
                }
            }
        }
    }
}

@Composable
private fun DimensionPicker(
    variable: Variable,
    label: String,
    selected: VariableValue,
    state: DimensionPickerState = rememberDimensionPickerState(variable),
    onChange: (VariableValue) -> Unit,
) {
    LaunchedEffect(state.open, state.search) { state.loadOptions() }
    val value = selected.joinToString().ifBlank { strings.all }
    PickerBox(label, value, state.open, { state.open = it }, Modifier.width(DIMENSION_WIDTH), DIMENSION_WIDTH) {
        Field(strings.search, state.search, Modifier.fillMaxWidth().padding(horizontal = SPACE_8)) { state.search = it }
        ErrorText(state.options.exceptionOrNull()?.message)
        val options = state.options.getOrDefault(emptyList())
        LazyColumn(Modifier.width(DIMENSION_WIDTH).height((OPTION_HEIGHT * options.size).coerceAtMost(OPTIONS_HEIGHT))) {
            items(options, key = { it.value }) { option ->
                DimensionOption(option, variable.multi, checked = option.value in selected) {
                    if (variable.multi) {
                        onChange(if (option.value in selected) selected - option.value else selected + option.value)
                    } else {
                        onChange(listOf(option.value))
                        state.open = false
                    }
                }
            }
        }
    }
}

@Composable
private fun DimensionOption(
    option: DimensionValue,
    multi: Boolean,
    checked: Boolean,
    onClick: () -> Unit,
) {
    val zone = displayZone()
    DropdownMenuItem(
        text = {
            Column {
                Text(option.value, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    strings.lastSeen(option.lastSeen.shortTime(zone)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        leadingIcon = if (multi) ({ Checkbox(checked = checked, onCheckedChange = null) }) else null,
        onClick = onClick,
        modifier = Modifier.height(OPTION_HEIGHT),
    )
}
