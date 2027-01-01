package com.anjo.statisticsui.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.api.ApiException
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.QueryResult
import com.anjo.statisticsui.model.TimeRange
import com.anjo.statisticsui.model.UnitDisplay
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.model.WidgetOptions
import com.anjo.statisticsui.model.WidgetView
import com.anjo.statisticsui.model.unitDisplay
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.LocalPrefs
import com.anjo.statisticsui.ui.common.Skeleton
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.anjo.statisticsui.ui.theme.SPACE_24
import com.anjo.statisticsui.ui.theme.SPACE_4
import com.anjo.statisticsui.ui.theme.SPACE_8
import com.anjo.statisticsui.ui.theme.warning
import kotlinx.datetime.IllegalTimeZoneException
import kotlinx.datetime.TimeZone

internal val CHART_TYPES = setOf("line", "area", "bar")
private val UNBUCKETED = setOf("", "raw", "none")
private val CHAR_WIDTH = 8.dp
private val MIN_COLUMN_WIDTH = 72.dp
private val MIN_TEXT_WIDTH = 120.dp
private val MAX_COLUMN_WIDTH = 280.dp
private const val GAUGE_START = 150f
private const val GAUGE_SWEEP = 240f

@Composable
fun Widget(
    widget: Widget,
    result: Result<QueryResult>?,
    dataset: Dataset?,
    modifier: Modifier = Modifier,
    range: TimeRange? = null,
    view: WidgetView = WidgetView(),
    onView: (WidgetView) -> Unit = {},
) {
    val data = result?.getOrNull()
    val zone = displayZone()
    val display = unitDisplay(widget.sharedUnit(data, dataset), LocalPrefs.current.units)
    val labelOf: (String) -> String = { dataset.labelOf(it) }
    Column(modifier) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val error = result?.exceptionOrNull()
            when {
                result == null -> {
                    Skeleton(Modifier.fillMaxSize())
                }

                (error as? ApiException)?.status == 400 -> {
                    Column {
                        Text(strings.missingDefinition, color = MaterialTheme.colorScheme.warning, fontWeight = FontWeight.Bold)
                        Text(
                            error.message.orEmpty(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                data == null -> {
                    ErrorText(error?.message ?: strings.widgetError)
                }

                data.series.all { it.rows.isEmpty() } -> {
                    Text(strings.noData, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                widget.type in CHART_TYPES -> {
                    val chart =
                        remember(
                            data,
                            widget.options.x,
                            display.unit,
                            dataset,
                        ) { lineChartData(data, widget.options.x ?: "ts", display, labelOf) }
                    if (chart == null) {
                        Text(strings.noData, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        SeriesChart(chart, widget, zone, display, view.zoom ?: range, { onView(view.copy(zoom = it)) }) {
                            display.unit ?: it.unit ?: dataset.unitOf(it.column)
                        }
                    }
                }

                widget.type == "stat" -> {
                    StatWidget(data, widget.options, zone, display, labelOf)
                }

                widget.type == "gauge" -> {
                    GaugeWidget(data, widget.options, display, labelOf)
                }

                widget.type == "table" -> {
                    TableWidget(remember(data, widget.options, zone, dataset) { tableData(data, widget.options.decimals, zone, labelOf) })
                }

                else -> {
                    Text(strings.unsupportedWidget(widget.type), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (data?.truncated == true) {
            Text(strings.truncated, color = MaterialTheme.colorScheme.warning, style = MaterialTheme.typography.labelMedium)
        }
        if (widget.type in CHART_TYPES && widget.query.bucket != "none") ChartView(data?.bucket.orEmpty(), view, onView)
    }
}

@Composable
private fun ChartView(
    bucket: String,
    view: WidgetView,
    onView: (WidgetView) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SPACE_16)) {
        Box {
            val current = if (bucket in UNBUCKETED) bucketText("raw") else strings.every(bucketText(bucket))
            ChartAction(current, strings.resolution) { open = true }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                (BUCKETS - "none").forEach { option ->
                    DropdownMenuItem(
                        text = { Text(bucketText(option)) },
                        onClick = {
                            open = false
                            onView(view.copy(bucket = option))
                        },
                    )
                }
            }
        }
        if (view.zoom != null) ChartAction(strings.showWholeRange) { onView(view.copy(zoom = null)) }
    }
}

@Composable
private fun ChartAction(
    text: String,
    label: String? = null,
    onClick: () -> Unit,
) {
    Text(
        text,
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.clickable(onClickLabel = label, role = Role.Button, onClick = onClick).padding(vertical = SPACE_4),
    )
}

@Composable
private fun StatWidget(
    result: QueryResult,
    options: WidgetOptions,
    zone: TimeZone,
    display: UnitDisplay,
    labelOf: (String) -> String,
) {
    val values = statValues(result, labelOf)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(SPACE_24), verticalArrangement = Arrangement.spacedBy(SPACE_8)) {
        values.forEach { (label, value) ->
            val number = value.number()
            Column {
                Text(
                    number?.let { formatValue(it, options, display) } ?: value.format(zone = zone).ifEmpty { "–" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = number?.let { thresholdColor(it, options.thresholds) } ?: MaterialTheme.colorScheme.onSurface,
                )
                Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun GaugeWidget(
    result: QueryResult,
    options: WidgetOptions,
    display: UnitDisplay,
    labelOf: (String) -> String,
) {
    val values = statValues(result, labelOf).mapNotNull { (label, v) -> v.number()?.let { label to it } }
    val min = options.min ?: 0.0
    val max = (options.max ?: 100.0).let { if (it <= min) min + 1 else it }
    val thresholds = options.thresholds.sortedBy { it.value }

    fun sweep(v: Double) = ((v - min) / (max - min)).coerceIn(0.0, 1.0).toFloat() * GAUGE_SWEEP
    FlowRow(horizontalArrangement = Arrangement.spacedBy(SPACE_24)) {
        values.forEach { (label, v) ->
            val color = thresholdColor(v, thresholds) ?: MaterialTheme.colorScheme.primary
            val track = MaterialTheme.colorScheme.surfaceContainerHighest
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val width = 12.dp.toPx()
                        val topLeft = Offset(width / 2, width / 2)
                        val arcSize = Size(size.width - width, size.height - width)
                        drawArc(track, GAUGE_START, GAUGE_SWEEP, false, topLeft, arcSize, style = Stroke(width))
                        thresholds.forEachIndexed { i, t ->
                            val end = thresholds.getOrNull(i + 1)?.value ?: max
                            parseColor(t.color)?.let { c ->
                                drawArc(
                                    c.copy(alpha = 0.35f),
                                    GAUGE_START + sweep(t.value),
                                    sweep(end) - sweep(t.value),
                                    false,
                                    topLeft,
                                    arcSize,
                                    style = Stroke(width),
                                )
                            }
                        }
                        drawArc(color, GAUGE_START, sweep(v), false, topLeft, arcSize, style = Stroke(width, cap = StrokeCap.Round))
                    }
                    Text(
                        formatValue(v, options, display),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

internal fun columnWidths(
    natural: List<Dp>,
    numeric: List<Boolean>,
    available: Dp,
): List<Dp> {
    val total = natural.fold(0.dp) { sum, width -> sum + width }
    if (total <= available) return natural.map { it * (available / total) }
    val text = natural.filterIndexed { i, _ -> !numeric[i] }.fold(0.dp) { sum, width -> sum + width }
    if (text == 0.dp) return natural
    val shrink = (text - (total - available)) / text
    return natural.mapIndexed { i, width -> if (numeric[i]) width else (width * shrink).coerceAtLeast(minOf(width, MIN_TEXT_WIDTH)) }
}

@Composable
private fun TableWidget(table: TableData) {
    val natural =
        table.columns.map {
            (CHAR_WIDTH * maxOf(it.label.length, it.widest) + CHAR_WIDTH).coerceIn(MIN_COLUMN_WIDTH, MAX_COLUMN_WIDTH)
        }
    val gaps = SPACE_8 * (natural.size - 1).coerceAtLeast(0)
    BoxWithConstraints {
        val widths = columnWidths(natural, table.columns.map { it.numeric }, maxWidth - gaps)
        Column(Modifier.horizontalScroll(rememberScrollState()).width(widths.fold(gaps) { sum, width -> sum + width })) {
            TableRow(table.columns.map { it.label }, table.columns, widths, header = true)
            HorizontalDivider()
            LazyColumn(Modifier.weight(1f)) {
                items(table.rows) { TableRow(it, table.columns, widths) }
            }
        }
    }
}

@Composable
private fun TableRow(
    cells: List<String>,
    columns: List<TableColumn>,
    widths: List<Dp>,
    header: Boolean = false,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = SPACE_4), horizontalArrangement = Arrangement.spacedBy(SPACE_8)) {
        cells.forEachIndexed { i, cell ->
            Text(
                cell,
                modifier = Modifier.width(widths[i]),
                textAlign = if (columns[i].numeric) TextAlign.End else TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = if (header) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
internal fun displayZone(): TimeZone {
    val id = LocalPrefs.current.timeZone
    return remember(id) { id?.let(::timeZoneOrNull) ?: TimeZone.currentSystemDefault() }
}

private fun timeZoneOrNull(id: String): TimeZone? =
    try {
        TimeZone.of(id)
    } catch (e: IllegalTimeZoneException) {
        null
    }
