package com.anjo.statisticsui.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.ChartLine
import com.anjo.statisticsui.model.LineChartData
import com.anjo.statisticsui.model.TimeRange
import com.anjo.statisticsui.model.UnitDisplay
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.model.WidgetOptions
import com.anjo.statisticsui.model.XAxisKind
import com.anjo.statisticsui.ui.theme.SPACE_12
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.anjo.statisticsui.ui.theme.SPACE_24
import com.anjo.statisticsui.ui.theme.SPACE_4
import com.anjo.statisticsui.ui.theme.SPACE_8
import com.anjo.statisticsui.ui.theme.series
import kotlinx.datetime.TimeZone
import kotlin.math.abs

private const val BAR_SHARE = 0.8
private const val AREA_ALPHA = 0.2f
private const val MAX_POINTS_WITH_DOTS = 60
private const val MAX_TOOLTIP_ROWS = 8
private const val MAX_CURRENT_VALUES = 4
private const val MIN_ROWS_FOR_VALUES = 3
private const val WIDEST_TIME_LABEL = "00-00"
private const val USUAL_VALUE_LABEL = "0000"
private val LINE_WIDTH = 2.dp
private val DOT_RADIUS = 3.dp
private val CURSOR_DOT_RADIUS = 5.dp
private val LEGEND_DOT = 8.dp
private val MIN_SELECTION = 8.dp
private val LEGEND_MAX_HEIGHT = 48.dp

private class Plot(
    val area: Rect,
    val xRange: ClosedFloatingPointRange<Double>,
    val yRange: ClosedFloatingPointRange<Double>,
) {
    private val xSpan = xRange.endInclusive - xRange.start

    fun x(value: Double) = if (xSpan > 0) area.left + ((value - xRange.start) / xSpan * area.width).toFloat() else area.center.x

    fun y(value: Double) = area.bottom - ((value - yRange.start) / (yRange.endInclusive - yRange.start) * area.height).toFloat()

    fun valueAt(px: Float) = xRange.start + (px - area.left) / area.width * xSpan
}

@Composable
internal fun SeriesChart(
    chart: LineChartData,
    widget: Widget,
    zone: TimeZone,
    display: UnitDisplay,
    range: TimeRange?,
    onZoom: (TimeRange) -> Unit,
    unitOf: (ChartLine) -> String?,
) {
    val options = widget.options
    val palette = MaterialTheme.colorScheme.series
    val colors =
        chart.lines.mapIndexed { i, line ->
            (options.colors[line.column] ?: options.colors[line.name])?.let(::parseColor) ?: palette[i % palette.size]
        }
    val current = chart.lines.size <= MAX_CURRENT_VALUES && widget.h >= MIN_ROWS_FOR_VALUES
    Column(Modifier.fillMaxSize()) {
        if (current) CurrentValues(chart, colors, options, unitOf)
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            PlotArea(chart, widget, colors, zone, display, range, onZoom, maxWidth, maxHeight)
        }
        if (current) return@Column
        FlowRow(
            Modifier.padding(top = SPACE_4).heightIn(max = LEGEND_MAX_HEIGHT).verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(SPACE_12),
        ) {
            chart.lines.forEachIndexed { i, line ->
                SeriesName(line.label + unitOf(line)?.let { " ($it)" }.orEmpty(), colors[i])
            }
        }
    }
}

@Composable
private fun CurrentValues(
    chart: LineChartData,
    colors: List<Color>,
    options: WidgetOptions,
    unitOf: (ChartLine) -> String?,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = SPACE_8),
        horizontalArrangement = Arrangement.spacedBy(SPACE_24),
    ) {
        chart.lines.forEachIndexed { i, line ->
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text(
                    line.points
                        .lastOrNull()
                        ?.let { formatValue(it.y, options, UnitDisplay(unitOf(line))) }
                        .orEmpty(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                SeriesName(line.label, colors[i])
            }
        }
    }
}

@Composable
private fun PlotArea(
    chart: LineChartData,
    widget: Widget,
    colors: List<Color>,
    zone: TimeZone,
    display: UnitDisplay,
    range: TimeRange?,
    onZoom: (TimeRange) -> Unit,
    width: Dp,
    height: Dp,
) {
    val options = widget.options
    val bars = widget.type == "bar"
    val scheme = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = scheme.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    var cursor by remember(chart) { mutableStateOf<Double?>(null) }
    var selection by remember(chart) { mutableStateOf<Pair<Float, Float>?>(null) }
    val zoom by rememberUpdatedState(onZoom)

    val yRange =
        remember(chart, options, bars) {
            valueRange(
                if (bars) minOf(chart.min, 0.0) else chart.min,
                if (bars) maxOf(chart.max, 0.0) else chart.max,
                options.min?.let(display::convert),
                options.max?.let(display::convert),
            )
        }
    val yTicks = remember(yRange, labelStyle) { numberTicks(yRange).map { it.at to measurer.measure(it.label, labelStyle) } }
    val spacing = remember(chart) { typicalSpacing(chart.xs) ?: 1.0 }
    val plot =
        remember(chart, yRange, yTicks, range, width, height, density) {
            with(density) {
                val gutter = SPACE_8.toPx()
                val label = yTicks.firstOrNull()?.second?.size
                val halfBar = if (bars) spacing / 2 else 0.0
                val labels = yTicks.map { it.second } + measurer.measure(USUAL_VALUE_LABEL, labelStyle)
                Plot(
                    Rect(
                        left = labels.maxOf { it.size.width } + gutter,
                        top = (label?.height ?: 0) / 2f,
                        right = width.toPx() - gutter,
                        bottom = height.toPx() - (label?.height ?: 0) - gutter,
                    ),
                    chart.xRange(range, halfBar),
                    yRange,
                )
            }
        }
    val xTicks =
        remember(chart, plot, zone, labelStyle) {
            val widest =
                when (chart.kind) {
                    XAxisKind.TIME -> WIDEST_TIME_LABEL
                    XAxisKind.NUMBER -> formatNumber(chart.xs.maxBy { formatNumber(it).length })
                    XAxisKind.TEXT -> chart.texts.maxBy { it.length }
                }
            val room = measurer.measure(widest, labelStyle).size.width + with(density) { SPACE_16.toPx() }
            val count = (plot.area.width / room).toInt().coerceIn(1, 8)
            when (chart.kind) {
                XAxisKind.TIME -> timeTicks(plot.xRange, count, zone)
                XAxisKind.NUMBER -> numberTicks(plot.xRange, count, whole = chart.xs.all { it % 1.0 == 0.0 })
                XAxisKind.TEXT -> textTicks(chart.texts, count)
            }.map { it.at to measurer.measure(it.label, labelStyle) }
        }
    if (plot.area.width <= 0 || plot.area.height <= 0) return

    val summary =
        chart.lines.joinToString { line ->
            val ys = line.points.map { it.y }
            if (ys.isEmpty()) line.label else "${line.label}: ${formatNumber(ys.min())} – ${formatNumber(ys.max())}"
        }
    Canvas(
        Modifier
            .fillMaxSize()
            .semantics { contentDescription = summary }
            .pointerInput(chart, plot) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val pointer = event.changes.first()
                        val touch = pointer.type == PointerType.Touch
                        val under = chart.nearest(plot.valueAt(pointer.position.x))
                        val at = pointer.position.x.coerceIn(plot.area.left, plot.area.right)
                        if (!touch && chart.kind == XAxisKind.TIME) {
                            when (event.type) {
                                PointerEventType.Press -> {
                                    selection = at to at
                                }

                                PointerEventType.Move -> {
                                    selection = selection?.copy(second = at)
                                }

                                PointerEventType.Release -> {
                                    val (from, to) = selection?.toList()?.sorted() ?: listOf(at, at)
                                    selection = null
                                    if (to - from >= MIN_SELECTION.toPx()) zoomRange(plot.valueAt(from), plot.valueAt(to))?.let { zoom(it) }
                                }
                            }
                        }
                        when (event.type) {
                            PointerEventType.Press -> cursor = under.takeUnless { touch && it == cursor }
                            PointerEventType.Move, PointerEventType.Enter -> if (!touch || cursor != null) cursor = under
                            PointerEventType.Exit -> if (!touch) cursor = null
                        }
                    }
                }
            },
    ) {
        drawAxes(plot, yTicks, xTicks, scheme.outlineVariant, scheme.outline)
        if (bars) {
            drawBars(chart, plot, colors, spacing)
        } else {
            drawLines(chart, plot, colors, filled = widget.type == "area")
        }
        selection?.let { (from, to) ->
            drawRect(
                scheme.primary.copy(alpha = AREA_ALPHA),
                Offset(minOf(from, to), plot.area.top),
                Size(abs(to - from), plot.area.height),
            )
        }
    }
    cursor?.let { x ->
        val rows =
            chart.lines.mapIndexedNotNull { i, line ->
                line.points.firstOrNull { it.x == x }?.let { Triple(line.label, it.y, colors[i]) }
            }
        Canvas(Modifier.fillMaxSize()) {
            val px = plot.x(x)
            drawLine(scheme.outline, Offset(px, plot.area.top), Offset(px, plot.area.bottom), 1.dp.toPx())
            if (!bars) {
                rows.forEach { (_, y, color) ->
                    drawCircle(scheme.surface, CURSOR_DOT_RADIUS.toPx() + 1.dp.toPx(), Offset(px, plot.y(y)))
                    drawCircle(color, CURSOR_DOT_RADIUS.toPx(), Offset(px, plot.y(y)))
                }
            }
        }
        CursorValues(chart.xLabel(x, zone), rows, options, display.unit, plot.x(x))
    }
}

@Composable
private fun CursorValues(
    title: String,
    rows: List<Triple<String, Double, Color>>,
    options: WidgetOptions,
    unit: String?,
    anchor: Float,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = MaterialTheme.shapes.small,
        shadowElevation = 2.dp,
        modifier =
            Modifier.layout { measurable, constraints ->
                val box = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                val gap = SPACE_12.roundToPx()
                val right = anchor.toInt() + gap
                val fitsRight = right + box.width <= constraints.maxWidth
                layout(constraints.constrainWidth(box.width), box.height) {
                    box.place(if (fitsRight) right else (anchor.toInt() - gap - box.width).coerceAtLeast(0), 0)
                }
            },
    ) {
        Column(Modifier.padding(SPACE_8)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            rows.sortedByDescending { it.second }.take(MAX_TOOLTIP_ROWS).forEach { (name, value, color) ->
                Row(horizontalArrangement = Arrangement.spacedBy(SPACE_8), verticalAlignment = Alignment.CenterVertically) {
                    SeriesName(name, color)
                    Text(
                        formatNumber(value, options.decimals) + unit?.let { " $it" }.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (rows.size > MAX_TOOLTIP_ROWS) {
                Text(strings.more(rows.size - MAX_TOOLTIP_ROWS), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun SeriesName(
    name: String,
    color: Color,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(SPACE_4), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(LEGEND_DOT).background(color, CircleShape))
        Text(name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun DrawScope.drawAxes(
    plot: Plot,
    yTicks: List<Pair<Double, TextLayoutResult>>,
    xTicks: List<Pair<Double, TextLayoutResult>>,
    grid: Color,
    baseline: Color,
) {
    val area = plot.area
    yTicks.forEach { (at, label) ->
        val y = plot.y(at)
        drawLine(grid, Offset(area.left, y), Offset(area.right, y), 1.dp.toPx())
        drawText(label, topLeft = Offset(area.left - SPACE_8.toPx() - label.size.width, y - label.size.height / 2f))
    }
    drawLine(baseline, Offset(area.left, area.bottom), Offset(area.right, area.bottom), 1.dp.toPx())
    xTicks.forEach { (at, label) ->
        val x = plot.x(at)
        drawLine(baseline, Offset(x, area.bottom), Offset(x, area.bottom + SPACE_4.toPx()), 1.dp.toPx())
        val left = (x - label.size.width / 2f).coerceIn(0f, (size.width - label.size.width).coerceAtLeast(0f))
        drawText(label, topLeft = Offset(left, size.height - label.size.height))
    }
}

private fun DrawScope.drawBars(
    chart: LineChartData,
    plot: Plot,
    colors: List<Color>,
    spacing: Double,
) {
    val group = (plot.x(chart.xs.first() + spacing) - plot.x(chart.xs.first())) * BAR_SHARE.toFloat()
    val width = group / chart.lines.size
    val zero = plot.y(0.0.coerceIn(plot.yRange))
    chart.lines.forEachIndexed { i, line ->
        line.points.forEach { point ->
            val y = plot.y(point.y)
            drawRect(
                colors[i],
                Offset(plot.x(point.x) - group / 2 + width * i, minOf(y, zero)),
                Size(maxOf(width - 1.dp.toPx(), 1f), abs(zero - y)),
            )
        }
    }
}

private fun DrawScope.drawLines(
    chart: LineChartData,
    plot: Plot,
    colors: List<Color>,
    filled: Boolean,
) {
    val dots = chart.xs.size <= MAX_POINTS_WITH_DOTS
    chart.lines.forEachIndexed { i, line ->
        line.segments(chart.kind).forEach { segment ->
            val points = segment.map { Offset(plot.x(it.x), plot.y(it.y)) }
            val path = Path().apply { points.forEachIndexed { n, p -> if (n == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
            if (filled) {
                val fill =
                    Path().apply {
                        addPath(path)
                        lineTo(points.last().x, plot.area.bottom)
                        lineTo(points.first().x, plot.area.bottom)
                        close()
                    }
                drawPath(fill, colors[i].copy(alpha = AREA_ALPHA))
            }
            drawPath(path, colors[i], style = Stroke(LINE_WIDTH.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            if (dots || points.size == 1) points.forEach { drawCircle(colors[i], DOT_RADIUS.toPx(), it) }
        }
    }
}
