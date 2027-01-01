package com.anjo.statisticsui.ui.dashboard

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.i18n.optionName
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.Dashboard
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.DimensionValue
import com.anjo.statisticsui.model.Variable
import com.anjo.statisticsui.model.VariableValue
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.Field
import com.anjo.statisticsui.ui.common.isCompact
import com.anjo.statisticsui.ui.theme.SPACE_4
import com.anjo.statisticsui.ui.theme.SPACE_8
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Arrow_drop_down
import kotlin.time.Duration

private val VALUE_MAX_WIDTH = 200.dp
private val DIMENSION_WIDTH = 320.dp
private val OPTION_HEIGHT = 56.dp
private val OPTIONS_HEIGHT = 336.dp

@Composable
fun VariableBar(
    dashboard: Dashboard,
    values: Map<String, VariableValue>,
    datasets: Map<String, Dataset>,
    range: Duration,
    onRange: (Duration) -> Unit,
    onChange: (String, VariableValue) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(SPACE_8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RangeFilter(range, onRange)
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
                    FilterPicker(
                        strings.resolution,
                        selected.firstOrNull().orEmpty(),
                        variable.options,
                        text = ::bucketText,
                    ) { onChange(variable.name, listOf(it)) }
                }
            }
        }
    }
}

@Composable
private fun RangeFilter(
    range: Duration,
    onRange: (Duration) -> Unit,
) {
    if (isCompact()) {
        val known = RANGES.map { (_, duration) -> duration.toIsoString() }
        FilterPicker(optionName("timeRange"), range.toIsoString(), known, text = ::rangeText) { onRange(Duration.parseIsoString(it)) }
    } else {
        RANGES.forEach { (label, duration) ->
            FilterChip(selected = range == duration, onClick = { onRange(duration) }, label = { Text(label) })
        }
    }
}

@Composable
private fun FilterPicker(
    label: String,
    value: String,
    options: List<String>,
    text: (String) -> String,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    FilterMenu(label, text(value), open, { open = it }) {
        options.forEach { option ->
            DropdownMenuItem(text = { Text(text(option)) }, onClick = {
                open = false
                onSelect(option)
            })
        }
    }
}

@Composable
private fun FilterMenu(
    label: String,
    value: String,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    menu: @Composable ColumnScope.() -> Unit,
) {
    Box {
        AssistChip(
            onClick = { onOpenChange(true) },
            label = {
                Row(horizontalArrangement = Arrangement.spacedBy(SPACE_4)) {
                    Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(value, Modifier.widthIn(max = VALUE_MAX_WIDTH), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            trailingIcon = { Icon(MaterialSymbols.Rounded.Arrow_drop_down, contentDescription = null) },
        )
        DropdownMenu(expanded = open, onDismissRequest = { onOpenChange(false) }, content = menu)
    }
}

@Composable
internal fun DimensionPicker(
    variable: Variable,
    label: String,
    selected: VariableValue,
    state: DimensionPickerState = rememberDimensionPickerState(variable),
    onChange: (VariableValue) -> Unit,
) {
    LaunchedEffect(state.open, state.search) { state.loadOptions() }
    val value = selected.joinToString().ifBlank { strings.all }
    FilterMenu(label, value, state.open, { state.open = it }) {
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
