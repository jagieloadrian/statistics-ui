package com.anjo.statisticsui.ui.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.anjo.statisticsui.i18n.optionName
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.Dashboard
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.Query
import com.anjo.statisticsui.model.QueryMeasure
import com.anjo.statisticsui.model.RelativeRange
import com.anjo.statisticsui.model.Threshold
import com.anjo.statisticsui.model.Variable
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.model.WidgetOptions
import com.anjo.statisticsui.model.teamName
import com.anjo.statisticsui.ui.common.CheckboxField
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.Field
import com.anjo.statisticsui.ui.common.GuardUnsaved
import com.anjo.statisticsui.ui.common.ListEditor
import com.anjo.statisticsui.ui.common.LocalLeaveGuard
import com.anjo.statisticsui.ui.common.NumberField
import com.anjo.statisticsui.ui.common.Picker
import com.anjo.statisticsui.ui.common.SectionCard
import com.anjo.statisticsui.ui.common.SectionTitle
import com.anjo.statisticsui.ui.common.TwoPanes
import com.anjo.statisticsui.ui.common.joinWords
import com.anjo.statisticsui.ui.theme.SPACE_12
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.anjo.statisticsui.ui.theme.SPACE_8
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Add
import com.composables.icons.materialsymbols.rounded.Arrow_downward
import com.composables.icons.materialsymbols.rounded.Arrow_upward
import com.composables.icons.materialsymbols.rounded.Bar_chart
import com.composables.icons.materialsymbols.rounded.Counter_1
import com.composables.icons.materialsymbols.rounded.Dashboard
import com.composables.icons.materialsymbols.rounded.Delete
import com.composables.icons.materialsymbols.rounded.Filter_alt
import com.composables.icons.materialsymbols.rounded.Show_chart
import com.composables.icons.materialsymbols.rounded.Speed
import com.composables.icons.materialsymbols.rounded.Table
import com.composables.icons.materialsymbols.rounded.Tune
import kotlin.time.Duration

private val WIDGET_TYPES = listOf("line", "area", "bar", "stat", "gauge", "table")
internal val BUCKETS = listOf("auto", "raw", "none", "1m", "5m", "10m", "30m", "1h", "6h", "1d")
private val AGGS = listOf("", "avg", "min", "max", "sum", "count", "first", "last", "at_max", "at_min")
private val VARIABLE_TYPES = listOf("dimension", "timeRange", "bucket")
private val SIZES = (1..12).map { it.toString() }
private val VISIBILITIES = listOf("private", GROUPS_VISIBILITY, "all")

@Composable
fun DashboardEditor(
    initial: Dashboard,
    onSave: suspend (Dashboard) -> Unit,
    onCancel: () -> Unit,
    state: DashboardEditorState = rememberDashboardEditorState(initial),
) {
    LaunchedEffect(state) { state.load() }
    val referenced = state.referencedDatasets
    LaunchedEffect(referenced) { state.loadDatasets(referenced) }

    val guard = LocalLeaveGuard.current
    GuardUnsaved(state.changed)
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(SPACE_8),
        ) { EditorFields(state) }
        HorizontalDivider()
        ErrorText(state.error)
        state.removed?.let { (_, widget) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(strings.deleted(widget.title.ifBlank { widget.id }), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = state::restoreWidget) { Text(strings.undo) }
            }
        }
        Row(Modifier.padding(top = SPACE_8), horizontalArrangement = Arrangement.spacedBy(SPACE_8)) {
            Button(onClick = { state.save(onSave) }) { Text(strings.saveDashboard) }
            TextButton(onClick = { guard.leave(onCancel) }) { Text(strings.cancel) }
        }
    }
}

@Composable
private fun EditorFields(state: DashboardEditorState) {
    val dashboard = state.dashboard
    TwoPanes(
        start = {
            SectionCard(strings.details, MaterialSymbols.Rounded.Tune) { DashboardSettings(state) }
            ListEditor(
                strings.variables,
                strings.addVariable,
                dashboard.variables,
                { state.dashboard = dashboard.copy(variables = it) },
                { Variable("", "dimension") },
                { listOf(it.name, optionName(it.type)).joinWords() },
                icon = MaterialSymbols.Rounded.Filter_alt,
            ) { variable, set ->
                VariableRow(variable, state.datasetIds, state.datasets, set)
            }
            ErrorText(state.errors["variables"])
        },
        end = {
            SectionCard(strings.widgets, MaterialSymbols.Rounded.Dashboard) {
                dashboard.widgets.forEachIndexed { index, widget -> WidgetEntry(state, index, widget) }
                ErrorText(state.errors["widgets"])
                TextButton(onClick = state::addWidget) {
                    Icon(MaterialSymbols.Rounded.Add, contentDescription = null)
                    Text(strings.addWidget, Modifier.padding(start = SPACE_8))
                }
            }
        },
    )
}

@Composable
private fun DashboardSettings(state: DashboardEditorState) {
    val dashboard = state.dashboard
    Field(strings.title, dashboard.title) { state.dashboard = dashboard.copy(title = it) }
    RangePicker(strings.defaultRange, dashboard.defaultRange?.last) {
        state.dashboard = dashboard.copy(defaultRange = it?.let(::RelativeRange))
    }
    NumberField(
        strings.optional(strings.refreshEvery),
        dashboard.refreshSeconds?.toDouble(),
        help = strings.emptyTurnsOff,
        error = state.errors["refresh"],
        onBlur = { state.shown.leave("refresh") },
    ) {
        state.dashboard = dashboard.copy(refreshSeconds = it?.toInt())
    }
    Picker(strings.visibleTo, dashboard.visibility, VISIBILITIES, text = ::optionName) {
        state.dashboard =
            dashboard.copy(visibility = it)
    }
    if (dashboard.visibility == GROUPS_VISIBILITY) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(SPACE_8), verticalArrangement = Arrangement.spacedBy(SPACE_8)) {
            Text(
                if (state.teams.isEmpty()) strings.noTeams else strings.sharedWith,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            state.teams.forEach { team ->
                FilterChip(
                    selected = team in state.shared,
                    onClick = { state.toggleShare(team) },
                    label = { Text(teamName(team)) },
                )
            }
        }
    }
}

@Composable
private fun VariableRow(
    variable: Variable,
    datasetIds: List<String>,
    datasets: Map<String, Dataset>,
    set: (Variable) -> Unit,
) {
    Field(strings.name, variable.name) { set(variable.copy(name = it)) }
    Picker(strings.type, variable.type, VARIABLE_TYPES, text = ::optionName) {
        if (it != variable.type) set(Variable(variable.name, it))
    }
    when (variable.type) {
        "dimension" -> {
            Picker(strings.dataset, variable.dataset.orEmpty(), datasetIds) { set(variable.copy(dataset = it, dimension = null)) }
            Picker(strings.dimension, variable.dimension.orEmpty(), datasets[variable.dataset]?.dimensions?.map { it.name }.orEmpty()) {
                set(variable.copy(dimension = it))
            }
            CheckboxField(strings.multipleValues, variable.multi) { set(variable.copy(multi = it)) }
        }

        "timeRange" -> {
            RangePicker(strings.defaultRange, variable.default) { set(variable.copy(default = it)) }
        }

        "bucket" -> {
            CsvField(strings.options, variable.options, help = strings.resolutionsHelp) {
                set(variable.copy(options = it))
            }
            Picker(
                strings.defaultValue,
                variable.default.orEmpty(),
                variable.options,
                text = ::bucketText,
            ) { set(variable.copy(default = it)) }
        }
    }
}

@Composable
private fun WidgetEntry(
    state: DashboardEditorState,
    index: Int,
    widget: Widget,
) {
    val widgets = state.dashboard.widgets
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.medium) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .weight(1f)
                        .clickable(role = Role.Button) { state.toggleWidget(index) }
                        .padding(start = SPACE_16, top = SPACE_12, bottom = SPACE_12),
                    horizontalArrangement = Arrangement.spacedBy(SPACE_12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(widgetIcon(widget.type), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(widget.title.ifBlank { widget.id }, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${optionName(widget.type)}, ${widget.w}×${widget.h}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                IconButton(enabled = index > 0, onClick = { state.moveWidget(index, index - 1) }) {
                    Icon(
                        MaterialSymbols.Rounded.Arrow_upward,
                        contentDescription = strings.moveUp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(enabled = index < widgets.lastIndex, onClick = { state.moveWidget(index, index + 1) }) {
                    Icon(
                        MaterialSymbols.Rounded.Arrow_downward,
                        contentDescription = strings.moveDown,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { state.removeWidget(index) }) {
                    Icon(
                        MaterialSymbols.Rounded.Delete,
                        contentDescription = strings.delete,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (state.expandedWidget == index) {
                WidgetForm(widget, state.dashboard.variables, state.datasetIds, state.datasets) { state.updateWidget(index, it) }
            }
        }
    }
}

private fun widgetIcon(type: String) =
    when (type) {
        "bar" -> MaterialSymbols.Rounded.Bar_chart
        "gauge" -> MaterialSymbols.Rounded.Speed
        "stat" -> MaterialSymbols.Rounded.Counter_1
        "table" -> MaterialSymbols.Rounded.Table
        else -> MaterialSymbols.Rounded.Show_chart
    }

@Composable
private fun WidgetForm(
    w: Widget,
    variables: List<Variable>,
    datasetIds: List<String>,
    datasets: Map<String, Dataset>,
    onChange: (Widget) -> Unit,
) {
    val q = w.query
    val o = w.options
    val ds = datasets[q.dataset]
    val measures = ds?.let { it.measures.map { m -> m.name } + it.calculated.keys }.orEmpty()
    val fields = listOf("ts") + measures
    val dims = ds?.dimensions?.map { it.name }.orEmpty()

    fun setQuery(query: Query) = onChange(w.copy(query = query))

    fun setOptions(options: WidgetOptions) = onChange(w.copy(options = options))

    Column(Modifier.padding(SPACE_16), verticalArrangement = Arrangement.spacedBy(SPACE_16)) {
        Field(strings.title, w.title, help = strings.variableHelp) { onChange(w.copy(title = it)) }
        Picker(strings.type, w.type, WIDGET_TYPES, text = ::optionName) { onChange(w.copy(type = it)) }
        Row(horizontalArrangement = Arrangement.spacedBy(SPACE_16)) {
            Picker(strings.width, w.w.toString(), SIZES, Modifier.weight(1f)) { onChange(w.copy(w = it.toInt())) }
            Picker(strings.height, w.h.toString(), SIZES, Modifier.weight(1f)) { onChange(w.copy(h = it.toInt())) }
        }
        Picker(strings.dataset, q.dataset, datasetIds) {
            if (it != q.dataset) setQuery(defaultQuery(it, datasets[it], variables))
        }
        Picker(
            strings.resolution,
            q.bucket,
            BUCKETS + variables.filter { it.type == "bucket" }.map { "$" + it.name },
            text = ::bucketText,
        ) {
            setQuery(q.copy(bucket = it))
        }
        NumberField(strings.maxPoints, q.maxPoints.toDouble(), help = strings.maxPointsHelp) {
            it?.let { n -> setQuery(q.copy(maxPoints = n.toInt())) }
        }

        ListEditor(
            strings.measures,
            strings.addMeasure,
            q.measures,
            { setQuery(q.copy(measures = it)) },
            { QueryMeasure(measures.firstOrNull().orEmpty()) },
            { listOfNotNull(it.agg?.let(::optionName), it.field, it.alias?.let { alias -> strings.named(alias) }).joinToString(" ") },
        ) { m, set ->
            Picker(strings.field, m.field, fields) { set(m.copy(field = it)) }
            Picker(strings.aggregation, m.agg.orEmpty(), AGGS, text = ::optionName) { set(m.copy(agg = it.ifBlank { null })) }
            if (m.agg == "at_max" || m.agg == "at_min") {
                Picker(strings.byMeasure, m.by.orEmpty(), measures) { set(m.copy(by = it)) }
            }
            Field(strings.optional(strings.alias), m.alias.orEmpty()) { set(m.copy(alias = it.trim().ifBlank { null })) }
        }
        ListEditor(
            strings.filter,
            strings.addFilter,
            q.filter.toList(),
            { setQuery(q.copy(filter = it.toMap())) },
            { dims.firstOrNull { it !in q.filter }.orEmpty() to emptyList() },
            { (dim, allowed) -> "$dim: ${allowed.joinToString()}" },
        ) { (dim, allowed), set ->
            Picker(strings.dimension, dim, dims) { if (it != dim) set(it to emptyList()) }
            CsvField(strings.values, allowed, help = strings.valuesHelp) { set(dim to it) }
            if (dim in dims) {
                DimensionPicker(
                    Variable(dim, "dimension", dataset = q.dataset, dimension = dim, multi = true),
                    strings.fromList,
                    allowed,
                ) { set(dim to it) }
            }
        }
        SectionTitle(strings.groupBy)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(SPACE_8), verticalArrangement = Arrangement.spacedBy(SPACE_8)) {
            dims.forEach { dim ->
                val on = dim in q.groupBy
                FilterChip(
                    selected = on,
                    onClick = { setQuery(q.copy(groupBy = if (on) q.groupBy - dim else q.groupBy + dim)) },
                    label = { Text(dim) },
                )
            }
        }

        SectionTitle(strings.options)
        Picker(strings.xAxis, o.x ?: "ts", fields) { setOptions(o.copy(x = it.takeUnless { x -> x == "ts" })) }
        Field(strings.optional(strings.unit), o.unit.orEmpty()) { setOptions(o.copy(unit = it.ifBlank { null })) }
        NumberField(strings.optional(strings.decimals), o.decimals?.toDouble()) { setOptions(o.copy(decimals = it?.toInt())) }
        NumberField(strings.optional(strings.min), o.min) { setOptions(o.copy(min = it)) }
        NumberField(strings.optional(strings.max), o.max) { setOptions(o.copy(max = it)) }
        ListEditor(strings.colors, strings.addColor, o.colors.toList(), {
            setOptions(o.copy(colors = it.toMap()))
        }, { "" to "#4DD0E1" }, { (name, color) -> "$name $color".trim() }) { (name, color), set ->
            Field(strings.seriesOrMeasure, name) { set(it to color) }
            Field(strings.color, color, help = "#RRGGBB") { set(name to it) }
        }
        ListEditor(
            strings.thresholds,
            strings.addThreshold,
            o.thresholds,
            { setOptions(o.copy(thresholds = it)) },
            { Threshold(0.0, "#EF5350") },
            { "${formatNumber(it.value)}: ${it.color}" },
        ) { t, set ->
            NumberField(strings.fromValue, t.value) { it?.let { v -> set(t.copy(value = v)) } }
            Field(strings.color, t.color, help = "#RRGGBB") { set(t.copy(color = it)) }
        }
    }
}

@Composable
private fun RangePicker(
    label: String,
    value: String?,
    onSelect: (String?) -> Unit,
) {
    val known = RANGES.map { (_, duration) -> duration.toIsoString() }
    val current = value?.let { Duration.parseIsoStringOrNull(it)?.toIsoString() ?: it }.orEmpty()
    Picker(label, current, (listOf("") + known + current).distinct(), text = ::rangeText) { onSelect(it.ifBlank { null }) }
}

@Composable
private fun CsvField(
    label: String,
    values: List<String>,
    modifier: Modifier = Modifier,
    help: String? = null,
    onChange: (List<String>) -> Unit,
) {
    fun parse(text: String) = text.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    var text by remember { mutableStateOf(values.joinToString(", ")) }
    val changedOutside = parse(text) != values
    if (changedOutside) text = values.joinToString(", ")
    Field(label, text, modifier, help = help) {
        text = it
        onChange(parse(it))
    }
}
