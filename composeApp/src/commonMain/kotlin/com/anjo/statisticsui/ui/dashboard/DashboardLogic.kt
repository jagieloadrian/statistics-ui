package com.anjo.statisticsui.ui.dashboard

import com.anjo.statisticsui.model.Widget
import kotlin.math.roundToInt

internal const val COLUMNS = 12
private const val MIN_COLUMNS = 2
private const val MAX_ROWS = 12

data class WidgetSize(
    val columns: Int,
    val rows: Int,
)

internal fun Widget.size() = WidgetSize(span(), h.coerceAtLeast(1))

internal fun WidgetSize.draggedBy(
    columnsDragged: Float,
    rowsDragged: Float,
) = WidgetSize(
    (columns + columnsDragged.roundToInt()).coerceIn(minOf(MIN_COLUMNS, columns), COLUMNS),
    (rows + rowsDragged.roundToInt()).coerceIn(1, maxOf(MAX_ROWS, rows)),
)

internal fun layoutRows(widgets: List<Widget>): List<List<Widget>> =
    widgets.fold(mutableListOf<MutableList<Widget>>()) { rows, w ->
        val last = rows.lastOrNull()
        if (last != null && last.sumOf { it.span() } + w.span() <= COLUMNS) last += w else rows += mutableListOf(w)
        rows
    }

internal fun Widget.span() = w.coerceIn(1, COLUMNS)

internal fun List<Widget>.movedTo(
    widgetId: String,
    targetId: String,
): List<Widget> {
    val moved = firstOrNull { it.id == widgetId } ?: return this
    val target = indexOfFirst { it.id == targetId }
    if (target < 0) return this
    return (this - moved).toMutableList().apply { add(target, moved) }
}

internal fun <T> List<T>.swap(
    i: Int,
    j: Int,
) = toMutableList().also {
    it[i] = this[j]
    it[j] = this[i]
}
