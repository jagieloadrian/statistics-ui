package com.anjo.statisticsui

import com.anjo.statisticsui.model.ChartLine
import com.anjo.statisticsui.model.ChartPoint
import com.anjo.statisticsui.model.LineChartData
import com.anjo.statisticsui.model.QueryResult
import com.anjo.statisticsui.model.Series
import com.anjo.statisticsui.model.TimeRange
import com.anjo.statisticsui.model.XAxisKind
import com.anjo.statisticsui.ui.dashboard.lineChartData
import com.anjo.statisticsui.ui.dashboard.nearest
import com.anjo.statisticsui.ui.dashboard.numberTicks
import com.anjo.statisticsui.ui.dashboard.segments
import com.anjo.statisticsui.ui.dashboard.textTicks
import com.anjo.statisticsui.ui.dashboard.timeTicks
import com.anjo.statisticsui.ui.dashboard.valueRange
import com.anjo.statisticsui.ui.dashboard.xLabel
import com.anjo.statisticsui.ui.dashboard.xRange
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Instant

class ChartLogicTest :
    FunSpec({

        fun at(ts: String) = Instant.parse(ts).epochSeconds.toDouble()

        fun line(vararg xs: Double) = ChartLine("t", "t", xs.map { ChartPoint(it, 1.0) })

        test("lineBreaksWhereDataIsMissing") {
            // given
            val hour = 3600.0

            // when and then
            line(0.0, hour, 2 * hour, 20 * hour, 21 * hour).segments(XAxisKind.TIME).map { it.size } shouldBe listOf(3, 2)
            line(0.0, hour, 3 * hour, 4 * hour).segments(XAxisKind.TIME).map { it.size } shouldBe listOf(4)
            line(1.0, 2.0, 3.0, 90.0).segments(XAxisKind.NUMBER).map { it.size } shouldBe listOf(4)
            line(1.0).segments(XAxisKind.TIME).map { it.size } shouldBe listOf(1)
            line().segments(XAxisKind.TIME) shouldBe emptyList()
        }

        test("valueAxisUsesRoundNumbers") {
            // when
            val range = valueRange(42.1, 56.35, null, null)

            // then
            range shouldBe 40.0..60.0
            numberTicks(range).map { it.label } shouldBe listOf("40", "45", "50", "55", "60")
            numberTicks(0.0..1.0).map { it.label } shouldBe listOf("0.0", "0.2", "0.4", "0.6", "0.8", "1.0")
        }

        test("flatLineSitsAwayFromTheEdges") {
            // when
            val range = valueRange(2156.93, 2156.93, null, null)

            // then
            (range.start < 2000.0 && range.endInclusive > 2300.0) shouldBe true
            valueRange(0.0, 0.0, null, null) shouldBe -1.0..1.0
        }

        test("fixedBoundsAreKept") {
            // when and then
            valueRange(3.0, 7.0, -5.0, 42.0) shouldBe -5.0..42.0
            valueRange(3.0, 7.0, 10.0, null).start shouldBe 10.0
            valueRange(3.0, 7.0, 10.0, 10.0).let { it.endInclusive > it.start } shouldBe true
        }

        test("timeTicksFollowTheWallClock") {
            // given
            val zone = TimeZone.of("Europe/Warsaw")
            val day = at("2026-12-29T16:20:00Z")..at("2026-12-30T16:20:00Z")

            // when and then
            timeTicks(day, 5, zone).map { it.label } shouldBe listOf("18:00", "12-30", "06:00", "12:00")
            timeTicks(day, 2, zone).map { it.label } shouldBe listOf("12-30", "12:00")
            timeTicks(at("2026-12-01T00:00:00Z")..at("2026-12-30T00:00:00Z"), 5, zone).size shouldBe 4
        }

        test("timeTicksStayOnTheHourWhenTheClockChanges") {
            // given
            val zone = TimeZone.of("Europe/Warsaw")

            // when
            val ticks = timeTicks(at("2026-10-24T22:00:00Z")..at("2026-10-25T23:00:00Z"), 5, zone)

            // then
            ticks.map { it.label } shouldBe listOf("10-25", "06:00", "12:00", "18:00", "10-26")
            ticks[1].at shouldBe at("2026-10-25T05:00:00Z")
        }

        test("timeAxisCoversTheWholeChosenRange") {
            // given
            val range = TimeRange(Instant.parse("2026-10-24T00:00:00Z"), Instant.parse("2026-10-25T00:00:00Z"))
            val rows = listOf("2026-10-24T10:00:00Z", "2026-10-24T11:00:00Z").map { listOf(JsonPrimitive(it), JsonPrimitive(1)) }
            val chart = lineChartData(QueryResult(series = listOf(Series(columns = listOf("ts", "t"), rows = rows)))).shouldNotBeNull()

            // when and then
            chart.xRange(range) shouldBe at("2026-10-24T00:00:00Z")..at("2026-10-25T00:00:00Z")
            chart.xRange(null) shouldBe at("2026-10-24T10:00:00Z")..at("2026-10-24T11:00:00Z")
        }

        test("textAxisKeepsItsNames") {
            // given
            val rows = listOf("b", "a", "c").map { listOf(JsonPrimitive(it), JsonPrimitive(1)) }

            // when
            val chart: LineChartData =
                lineChartData(QueryResult(series = listOf(Series(columns = listOf("room", "t"), rows = rows))), "room").shouldNotBeNull()

            // then
            chart.kind shouldBe XAxisKind.TEXT
            chart.xLabel(chart.nearest(0.8), TimeZone.UTC) shouldBe "b"
            textTicks(chart.texts, 2).map { it.label } shouldBe listOf("a", "c")
        }
    })
