package com.anjo.statisticsui.ui.dashboard

import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.ChartLine
import com.anjo.statisticsui.model.ChartPoint
import com.anjo.statisticsui.model.LineChartData
import com.anjo.statisticsui.model.QueryResult
import com.anjo.statisticsui.model.TimeRange
import com.anjo.statisticsui.model.UnitDisplay
import com.anjo.statisticsui.model.XAxisKind
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.time.Instant

private const val GAP_FACTOR = 3
private const val Y_STEPS = 5
private const val FLAT_LINE_MARGIN = 0.1
private const val MAX_TICK_DECIMALS = 9
private const val MINUTE = 60L
private const val HOUR = 60 * MINUTE
private const val DAY = 24 * HOUR
private val TIME_STEPS =
    listOf(1, 2, 5, 10, 15, 30).map { it * MINUTE } +
        listOf(1, 2, 3, 6, 12).map { it * HOUR } +
        listOf(1, 2, 7, 14, 30, 90, 180, 365).map { it * DAY }

internal data class AxisTick(
    val at: Double,
    val label: String,
)

internal fun lineChartData(
    result: QueryResult,
    xColumn: String = "ts",
    display: UnitDisplay = UnitDisplay(null),
    labelOf: (String) -> String = { it },
): LineChartData? {
    val raw =
        result.series
            .flatMap { s ->
                val x = s.columns.indexOf(xColumn)
                if (x < 0) {
                    emptyList()
                } else {
                    s.columns.indices.filter { it != x && s.columns[it] != "ts" }.map { c ->
                        val name = (s.dims.values + s.columns[c]).joinToString(" · ")
                        ChartLine(name, s.columns[c], emptyList(), s.labelOf(c, labelOf), s.dims[UNIT_DIMENSION]) to
                            s.rows.mapNotNull { r -> r[c].number()?.let { r[x].text() to display.convert(it) } }
                    }
                }
            }.filter { (_, points) -> points.isNotEmpty() }
    val keys = raw.flatMap { (_, points) -> points.map { it.first } }.distinct()
    if (keys.isEmpty()) return null
    val times = keys.associateWith { Instant.parseOrNull(it)?.epochSeconds?.toDouble() }
    val numbers = keys.associateWith { it.toDoubleOrNull() }
    val (kind, position) =
        when {
            null !in times.values -> XAxisKind.TIME to times
            null !in numbers.values -> XAxisKind.NUMBER to numbers
            else -> XAxisKind.TEXT to keys.sorted().withIndex().associate { (i, key) -> key to i.toDouble() }
        }
    val lines =
        raw.map { (line, points) ->
            line.copy(points = points.mapNotNull { (key, y) -> position[key]?.let { ChartPoint(it, y) } }.sortedBy { it.x })
        }
    val ys = lines.flatMap { line -> line.points.map { it.y } }
    return LineChartData(
        kind = kind,
        xs =
            position.values
                .filterNotNull()
                .distinct()
                .sorted(),
        texts = if (kind == XAxisKind.TEXT) keys.sorted() else emptyList(),
        lines = lines,
        min = ys.min(),
        max = ys.max(),
    )
}

internal fun typicalSpacing(xs: List<Double>): Double? =
    xs
        .zipWithNext { a, b -> b - a }
        .sorted()
        .let { it.getOrNull(it.size / 2) }

internal fun ChartLine.segments(kind: XAxisKind): List<List<ChartPoint>> {
    val longest = typicalSpacing(points.map { it.x })?.times(GAP_FACTOR)
    if (kind != XAxisKind.TIME || longest == null) return listOf(points).filter { it.isNotEmpty() }
    val segments = mutableListOf(mutableListOf(points.first()))
    points.zipWithNext { previous, next ->
        if (next.x - previous.x > longest) segments += mutableListOf(next) else segments.last() += next
    }
    return segments
}

internal fun niceStep(
    span: Double,
    steps: Int,
): Double {
    val rough = span / steps
    val magnitude = 10.0.pow(floor(log10(rough)))
    return listOf(1.0, 2.0, 2.5, 5.0, 10.0).first { rough <= it * magnitude * (1 + 1e-9) } * magnitude
}

internal fun valueRange(
    min: Double,
    max: Double,
    fixedMin: Double?,
    fixedMax: Double?,
): ClosedFloatingPointRange<Double> {
    val margin = if (max > min) 0.0 else (abs(min) * FLAT_LINE_MARGIN).takeIf { it > 0 } ?: 1.0
    val low = fixedMin ?: (min - margin)
    val high = (fixedMax ?: (max + margin)).let { if (it > low) it else low + 1 }
    val step = niceStep(high - low, Y_STEPS)
    return (fixedMin ?: (floor(low / step + 1e-9) * step))..(if (fixedMax == high) high else ceil(high / step - 1e-9) * step)
}

internal fun numberTicks(
    range: ClosedFloatingPointRange<Double>,
    maxTicks: Int = Y_STEPS,
    whole: Boolean = false,
): List<AxisTick> {
    val span = range.endInclusive - range.start
    if (span <= 0) return listOf(AxisTick(range.start, formatNumber(range.start)))
    val step = niceStep(span, maxTicks).let { if (whole) ceil(it) else it }
    val decimals =
        (0..MAX_TICK_DECIMALS).first {
            val scaled = step * 10.0.pow(it)
            it == MAX_TICK_DECIMALS || abs(scaled - scaled.roundToLong()) < 1e-6
        }
    val first = ceil(range.start / step - 1e-9).roundToLong()
    val last = floor(range.endInclusive / step + 1e-9).roundToLong()
    return (first..last).map { AxisTick(it * step, formatNumber(it * step, decimals)) }
}

internal fun timeTicks(
    range: ClosedFloatingPointRange<Double>,
    maxTicks: Int,
    zone: TimeZone,
): List<AxisTick> {
    val span = range.endInclusive - range.start
    val step = TIME_STEPS.firstOrNull { span / it <= maxTicks } ?: TIME_STEPS.last()

    fun wallClock(at: Double): Long {
        val instant = Instant.fromEpochSeconds(at.toLong())
        return instant.toLocalDateTime(zone).toInstant(TimeZone.UTC).epochSeconds
    }
    val first = ceil(wallClock(range.start).toDouble() / step).toLong()
    val last = wallClock(range.endInclusive) / step
    return (first..last).map {
        val local = Instant.fromEpochSeconds(it * step).toLocalDateTime(TimeZone.UTC)
        val midnight = local.hour == 0 && local.minute == 0
        AxisTick(
            local.toInstant(zone).epochSeconds.toDouble(),
            if (midnight) strings.date(local.month.number.two(), local.day.two()) else "${local.hour.two()}:${local.minute.two()}",
        )
    }
}

internal fun textTicks(
    texts: List<String>,
    maxTicks: Int,
): List<AxisTick> {
    val step = ceil(texts.size.toDouble() / maxTicks).toInt().coerceAtLeast(1)
    return texts.indices.step(step).map { AxisTick(it.toDouble(), texts[it]) }
}

internal fun LineChartData.xLabel(
    x: Double,
    zone: TimeZone,
): String =
    when (kind) {
        XAxisKind.TIME -> Instant.fromEpochSeconds(x.toLong()).toString().shortTime(zone)
        XAxisKind.NUMBER -> formatNumber(x)
        XAxisKind.TEXT -> texts[x.toInt()]
    }

internal fun zoomRange(
    from: Double,
    to: Double,
): TimeRange? = TimeRange(Instant.fromEpochSeconds(from.toLong()), Instant.fromEpochSeconds(to.toLong())).takeIf { to - from >= MINUTE }

internal fun LineChartData.xRange(
    range: TimeRange?,
    margin: Double = 0.0,
): ClosedFloatingPointRange<Double> {
    val first = xs.first() - margin
    val last = xs.last() + margin
    if (kind != XAxisKind.TIME || range == null) return first..last
    return minOf(first, range.from.epochSeconds.toDouble())..maxOf(last, range.to.epochSeconds.toDouble())
}

internal fun LineChartData.nearest(x: Double): Double = xs.minBy { abs(it - x) }
