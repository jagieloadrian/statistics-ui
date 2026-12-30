package com.anjo.statisticsui.model

internal data class ChartPoint(
    val x: Double,
    val y: Double,
)

internal data class ChartLine(
    val name: String,
    val column: String,
    val points: List<ChartPoint>,
    val label: String = name,
    val unit: String? = null,
)

internal enum class XAxisKind { TIME, NUMBER, TEXT }

internal class LineChartData(
    val kind: XAxisKind,
    val xs: List<Double>,
    val texts: List<String>,
    val lines: List<ChartLine>,
    val min: Double,
    val max: Double,
)
