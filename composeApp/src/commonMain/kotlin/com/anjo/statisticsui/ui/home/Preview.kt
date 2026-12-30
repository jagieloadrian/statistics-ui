package com.anjo.statisticsui.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.api.PlatformApi
import com.anjo.statisticsui.api.runSuspendCatching
import com.anjo.statisticsui.model.ChartPoint
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.QueryResult
import com.anjo.statisticsui.model.TimeRange
import com.anjo.statisticsui.model.UnitDisplay
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.model.unitDisplay
import com.anjo.statisticsui.ui.dashboard.CHART_TYPES
import com.anjo.statisticsui.ui.dashboard.UNIT_DIMENSION
import com.anjo.statisticsui.ui.dashboard.formatValue
import com.anjo.statisticsui.ui.dashboard.initialDuration
import com.anjo.statisticsui.ui.dashboard.initialValues
import com.anjo.statisticsui.ui.dashboard.labelOf
import com.anjo.statisticsui.ui.dashboard.lineChartData
import com.anjo.statisticsui.ui.dashboard.number
import com.anjo.statisticsui.ui.dashboard.resolve
import com.anjo.statisticsui.ui.dashboard.segments
import com.anjo.statisticsui.ui.dashboard.sharedUnit
import com.anjo.statisticsui.ui.dashboard.statValues
import com.anjo.statisticsui.ui.dashboard.unitOf

private val NUMBER_TYPES = setOf("stat", "gauge")
private const val AREA_ALPHA = 0.16f
private val LINE_WIDTH = 2.dp

internal data class Preview(
    val label: String,
    val value: String,
    val lines: List<List<ChartPoint>> = emptyList(),
)

internal suspend fun loadPreview(
    id: String,
    units: String,
    api: PlatformApi,
): Preview? {
    val dashboard = api.dashboard(id)
    val widget =
        dashboard.widgets.firstOrNull { it.type in CHART_TYPES }
            ?: dashboard.widgets.firstOrNull { it.type in NUMBER_TYPES }
            ?: return null
    val result = api.query(resolve(widget.query, initialValues(dashboard, api), TimeRange.last(initialDuration(dashboard))))
    val dataset = runSuspendCatching { api.dataset(widget.query.dataset) }.getOrNull()
    return previewOf(widget, result, dataset, units)
}

internal fun previewOf(
    widget: Widget,
    result: QueryResult,
    dataset: Dataset?,
    units: String,
): Preview? {
    val x = widget.options.x ?: "ts"
    val column =
        result.series
            .firstOrNull()
            ?.columns
            ?.firstOrNull { it != x && it != "ts" }
    val shared = widget.sharedUnit(result, dataset)
    val firstDims =
        result.series
            .firstOrNull()
            ?.dims
            .orEmpty()
    val ownUnit = firstDims[UNIT_DIMENSION] ?: column?.let { dataset.unitOf(it) }
    val display = if (shared != null) unitDisplay(shared, units) else UnitDisplay(ownUnit)
    val labelOf: (String) -> String = { dataset.labelOf(it) }
    if (widget.type in NUMBER_TYPES) {
        return statValues(result, labelOf).firstNotNullOfOrNull { (label, value) ->
            value.number()?.let { Preview(label, formatValue(it, widget.options, display)) }
        }
    }
    val chart = lineChartData(result, x, labelOf = labelOf) ?: return null
    val line = chart.lines.firstOrNull { it.points.isNotEmpty() } ?: return null
    return Preview(line.label, formatValue(line.points.last().y, widget.options, display), line.segments(chart.kind))
}

@Composable
internal fun Sparkline(
    lines: List<List<ChartPoint>>,
    modifier: Modifier,
) {
    val color = MaterialTheme.colorScheme.primary
    val points = remember(lines) { lines.flatten() }
    if (points.size < 2) return
    val left = points.first().x
    val width = points.last().x - left
    val low = points.minOf { it.y }
    val height = points.maxOf { it.y } - low
    Canvas(modifier) {
        val inset = LINE_WIDTH.toPx()

        fun place(point: ChartPoint) =
            Offset(
                (if (width > 0) ((point.x - left) / width).toFloat() else 0.5f) * size.width,
                inset + (if (height > 0) (1 - (point.y - low) / height).toFloat() else 0.5f) * (size.height - 2 * inset),
            )
        lines.forEach { segment ->
            val placed = segment.map(::place)
            val line = Path().apply { placed.forEachIndexed { i, at -> if (i == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y) } }
            val area =
                Path().apply {
                    addPath(line)
                    lineTo(placed.last().x, size.height)
                    lineTo(placed.first().x, size.height)
                    close()
                }
            drawPath(area, color.copy(alpha = AREA_ALPHA))
            drawPath(line, color, style = Stroke(LINE_WIDTH.toPx(), cap = StrokeCap.Round))
        }
    }
}
