package com.anjo.statisticsui.ui.dashboard

import androidx.compose.ui.graphics.Color
import com.anjo.statisticsui.i18n.optionName
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.QueryResult
import com.anjo.statisticsui.model.Series
import com.anjo.statisticsui.model.Threshold
import com.anjo.statisticsui.model.UnitDisplay
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.model.WidgetOptions
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.time.Instant

internal class TableColumn(
    val label: String,
    val numeric: Boolean,
    val widest: Int,
)

internal class TableData(
    val columns: List<TableColumn>,
    val rows: List<List<String>>,
)

internal fun tableData(
    result: QueryResult,
    decimals: Int? = null,
    zone: TimeZone = TimeZone.UTC,
    labelOf: (String) -> String = { it },
): TableData {
    val dims = result.series.flatMap { it.dims.keys }.distinct()
    val names = dims + result.series.flatMap { it.columns }.distinct()
    val cells =
        result.series.flatMap { s ->
            s.rows.map { row -> names.map { name -> s.dims[name]?.let(::JsonPrimitive) ?: row.getOrNull(s.columns.indexOf(name)) } }
        }
    val filled = names.indices.filter { i -> i < dims.size || cells.any { it[i] != null && it[i] !is JsonNull } }
    val rows = cells.map { row -> filled.map { row[it]?.format(decimals, zone).orEmpty() } }
    return TableData(
        filled.mapIndexed { column, i ->
            val label = labelOf(names[i])
            TableColumn(label, cells.all { it[i].isNumberOrMissing() }, rows.maxOfOrNull { it[column].length } ?: 0)
        },
        rows,
    )
}

private fun JsonElement?.isNumberOrMissing() =
    this == null || this is JsonNull || (this is JsonPrimitive && !isString && doubleOrNull != null)

private val WORD_BREAK = Regex("(?<=[a-z0-9])(?=[A-Z])|[_-]")

internal fun humanize(name: String) = name.split(WORD_BREAK).joinToString(" ") { it.lowercase() }.replaceFirstChar { it.uppercase() }

internal fun Dataset?.labelOf(column: String): String =
    this
        ?.measures
        ?.firstOrNull { it.name == column }
        ?.label
        ?.ifBlank { null }
        ?: this
            ?.dimensions
            ?.firstOrNull { it.name == column }
            ?.label
            ?.ifBlank { null }
        ?: humanize(column)

internal fun Dataset?.unitOf(column: String): String? = this?.measures?.firstOrNull { it.name == column }?.unit

internal fun Widget.sharedUnit(
    result: QueryResult?,
    dataset: Dataset?,
): String? {
    val x = options.x ?: "ts"
    val units =
        result?.series.orEmpty().flatMap { s ->
            s.columns.filter { it != x && it != "ts" }.map { s.dims[UNIT_DIMENSION] ?: dataset.unitOf(it) }
        }
    return options.unit ?: units.distinct().singleOrNull()
}

private val BUCKET_UNITS = mapOf('m' to "min", 'h' to "h", 'd' to "d")

internal fun bucketText(bucket: String): String =
    BUCKET_UNITS[bucket.lastOrNull()]?.takeIf { bucket.dropLast(1).toIntOrNull() != null }?.let { "${bucket.dropLast(1)} $it" }
        ?: when (bucket) {
            "raw" -> strings.allPoints
            else -> if (bucket.startsWith("$")) bucket else optionName(bucket)
        }

internal const val UNIT_DIMENSION = "unit"

internal fun Series.labelOf(
    column: Int,
    measureLabel: (String) -> String,
): String {
    val names = dims.filterKeys { it != UNIT_DIMENSION }.values
    val filled = columns.indices.count { c -> columns[c] != "ts" && rows.any { it[c] !is JsonNull } }
    return (if (names.isNotEmpty() && filled == 1) names else names + measureLabel(columns[column])).joinToString(" · ")
}

internal fun statValues(
    result: QueryResult,
    labelOf: (String) -> String = { it },
): List<Pair<String, JsonElement>> =
    result.series.flatMap { s ->
        val row = s.rows.lastOrNull() ?: return@flatMap emptyList()
        s.columns.indices
            .filter { s.columns[it] != "ts" }
            .map { c -> s.labelOf(c, labelOf) to row[c] }
    }

internal fun JsonElement.text() = (this as? JsonPrimitive)?.content ?: toString()

internal fun JsonElement.number(): Double? =
    (this as? JsonPrimitive)?.let { it.doubleOrNull ?: it.booleanOrNull?.let { b -> if (b) 1.0 else 0.0 } }

internal fun JsonElement.format(
    decimals: Int? = null,
    zone: TimeZone = TimeZone.UTC,
): String {
    val p = this as? JsonPrimitive ?: return toString()
    if (p is JsonNull) return ""
    val d = if (p.isString) null else p.doubleOrNull
    return d?.let { formatNumber(it, decimals) } ?: p.content.shortTime(zone)
}

internal fun formatValue(
    v: Double,
    options: WidgetOptions,
    display: UnitDisplay,
) = formatNumber(display.convert(v), options.decimals) + display.unit?.let { " $it" }.orEmpty()

internal fun formatNumber(
    d: Double,
    decimals: Int? = null,
): String {
    if (decimals == null) {
        return if (d % 1.0 == 0.0 &&
            abs(d) < 1e15
        ) {
            d.toLong().toString()
        } else {
            ((d * 100).roundToLong() / 100.0).toString().replace(".", strings.decimalSeparator)
        }
    }
    val places = decimals.coerceIn(0, 9)
    val scale = 10.0.pow(places).toLong()
    val n = (abs(d) * scale).roundToLong()
    val sign = if (d < 0 && n != 0L) "-" else ""
    return sign + (n / scale) + if (places == 0) "" else strings.decimalSeparator + (n % scale).toString().padStart(places, '0')
}

internal fun thresholdColor(
    v: Double,
    thresholds: List<Threshold>,
): Color? =
    thresholds
        .sortedBy { it.value }
        .lastOrNull { v >= it.value }
        ?.color
        ?.let(::parseColor)

internal fun parseColor(hex: String): Color? =
    hex
        .removePrefix("#")
        .takeIf { it.length == 6 }
        ?.toLongOrNull(16)
        ?.let { Color(0xFF000000 or it) }

internal fun String.shortTime(zone: TimeZone = TimeZone.UTC): String {
    if (!(length >= 16 && this[4] == '-' && this[7] == '-' && this[10] == 'T')) return this
    val t =
        Instant.parseOrNull(this)?.toLocalDateTime(zone) ?: return "${strings.date(substring(5, 7), substring(8, 10))} ${substring(11, 16)}"
    return "${strings.date(t.month.number.two(), t.day.two())} ${t.hour.two()}:${t.minute.two()}"
}

internal fun Int.two() = toString().padStart(2, '0')
