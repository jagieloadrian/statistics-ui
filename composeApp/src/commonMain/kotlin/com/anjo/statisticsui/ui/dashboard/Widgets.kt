package com.anjo.statisticsui.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.api.ApiException
import com.anjo.statisticsui.model.QueryResult
import com.anjo.statisticsui.model.UnitDisplay
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.model.WidgetOptions
import com.anjo.statisticsui.model.unitDisplay
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.LocalPrefs
import com.anjo.statisticsui.ui.theme.MEDIUM_PADDING
import com.anjo.statisticsui.ui.theme.SMALL_PADDING
import com.anjo.statisticsui.ui.theme.warning
import kotlinx.datetime.IllegalTimeZoneException
import kotlinx.datetime.TimeZone

private const val MAX_TABLE_ROWS = 200
private const val GAUGE_START = 150f
private const val GAUGE_SWEEP = 240f

@Composable
fun Widget(
    widget: Widget,
    result: Result<QueryResult>?,
    modifier: Modifier = Modifier,
) {
    val data = result?.getOrNull()
    val zone = displayZone()
    val display = unitDisplay(widget.options.unit, LocalPrefs.current.units)
    Column(modifier) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val error = result?.exceptionOrNull()
            when {
                result == null -> {
                    CircularProgressIndicator()
                }

                (error as? ApiException)?.status == 400 -> {
                    Column {
                        Text("Missing data definition", color = MaterialTheme.colorScheme.warning, fontWeight = FontWeight.Bold)
                        Text(
                            error.message.orEmpty(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                data == null -> {
                    ErrorText(error?.message ?: "Couldn't load this widget. Try again later.")
                }

                data.series.all { it.rows.isEmpty() } -> {
                    Text("No data in range", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                widget.type in setOf("line", "area", "bar") -> {
                    val chart = remember(data, widget.options.x, display.unit) { lineChartData(data, widget.options.x ?: "ts", display) }
                    if (chart == null) {
                        Text("No data in range", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        SeriesChart(chart, widget, zone, display)
                    }
                }

                widget.type == "stat" -> {
                    StatWidget(data, widget.options, zone, display)
                }

                widget.type == "gauge" -> {
                    GaugeWidget(data, widget.options, display)
                }

                widget.type == "table" -> {
                    TableWidget(data, widget.options, zone)
                }

                else -> {
                    Text("Widget type '${widget.type}' is not supported yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        data
            ?.bucket
            ?.takeIf {
                it.isNotBlank()
            }?.let { Text("Bucket: $it", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium) }
    }
}

@Composable
private fun StatWidget(
    result: QueryResult,
    options: WidgetOptions,
    zone: TimeZone,
    display: UnitDisplay,
) {
    val values = remember(result) { statValues(result) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(MEDIUM_PADDING), verticalArrangement = Arrangement.spacedBy(SMALL_PADDING)) {
        values.forEach { (label, value) ->
            val number = value.number()
            Column {
                Text(
                    number?.let { formatValue(it, options, display) } ?: value.format(zone = zone),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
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
) {
    val values = remember(result) { statValues(result).mapNotNull { (label, v) -> v.number()?.let { label to it } } }
    val min = options.min ?: 0.0
    val max = (options.max ?: 100.0).let { if (it <= min) min + 1 else it }
    val thresholds = options.thresholds.sortedBy { it.value }

    fun sweep(v: Double) = ((v - min) / (max - min)).coerceIn(0.0, 1.0).toFloat() * GAUGE_SWEEP
    FlowRow(horizontalArrangement = Arrangement.spacedBy(MEDIUM_PADDING)) {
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
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TableWidget(
    result: QueryResult,
    options: WidgetOptions,
    zone: TimeZone,
) {
    val (header, rows) =
        remember(result, options.decimals, zone) {
            val dims = result.series.flatMap { it.dims.keys }.distinct()
            val columns = result.series.flatMap { it.columns }.distinct()
            dims + columns to
                result.series.flatMap { s ->
                    s.rows.map { r ->
                        dims.map { s.dims[it].orEmpty() } +
                            columns.map { c -> r.getOrNull(s.columns.indexOf(c))?.format(options.decimals, zone).orEmpty() }
                    }
                }
        }
    Column(Modifier.verticalScroll(rememberScrollState())) {
        TableRow(header, header = true)
        HorizontalDivider()
        rows.take(MAX_TABLE_ROWS).forEach { TableRow(it) }
        if (rows.size >
            MAX_TABLE_ROWS
        ) {
            Text("… ${rows.size - MAX_TABLE_ROWS} more rows", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TableRow(
    cells: List<String>,
    header: Boolean = false,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        cells.forEach {
            Text(
                it,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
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
