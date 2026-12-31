package com.anjo.statisticsui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.Dimension
import com.anjo.statisticsui.model.Measure
import com.anjo.statisticsui.model.Query
import com.anjo.statisticsui.model.QueryMeasure
import com.anjo.statisticsui.model.QueryResult
import com.anjo.statisticsui.model.Rejection
import com.anjo.statisticsui.model.Series
import com.anjo.statisticsui.model.SourceStatus
import com.anjo.statisticsui.model.Threshold
import com.anjo.statisticsui.model.UnitDisplay
import com.anjo.statisticsui.model.WidgetOptions
import com.anjo.statisticsui.model.platformJson
import com.anjo.statisticsui.ui.dashboard.bucketText
import com.anjo.statisticsui.ui.dashboard.columnWidths
import com.anjo.statisticsui.ui.dashboard.format
import com.anjo.statisticsui.ui.dashboard.formatValue
import com.anjo.statisticsui.ui.dashboard.humanize
import com.anjo.statisticsui.ui.dashboard.labelOf
import com.anjo.statisticsui.ui.dashboard.number
import com.anjo.statisticsui.ui.dashboard.parseColor
import com.anjo.statisticsui.ui.dashboard.shortTime
import com.anjo.statisticsui.ui.dashboard.statValues
import com.anjo.statisticsui.ui.dashboard.tableData
import com.anjo.statisticsui.ui.dashboard.thresholdColor
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray

class WidgetLogicTest :
    FunSpec({

        test("statShowsTheLastRowPerSeries") {
            // given
            val result =
                QueryResult(
                    series =
                        listOf(
                            Series(
                                mapOf("city" to "Krakow"),
                                listOf("ts", "temp"),
                                listOf(listOf(JsonPrimitive("t1"), JsonPrimitive(1)), listOf(JsonPrimitive("t2"), JsonPrimitive(2))),
                            ),
                            Series(columns = listOf("temp"), rows = emptyList()),
                        ),
                )

            // when and then
            statValues(result) shouldBe listOf("Krakow" to JsonPrimitive(2))
        }

        test("tableDropsEmptyColumnsAndMarksNumbers") {
            // given
            val dataset =
                Dataset(id = "home", measures = listOf(Measure("mean", label = "Average")), dimensions = listOf(Dimension("entity")))
            val row = listOf(JsonPrimitive("2026-10-27T12:30:00Z"), JsonPrimitive(21.5), JsonNull)
            val result = QueryResult(series = listOf(Series(mapOf("entity" to "lamp"), listOf("lastSeen", "mean", "state"), listOf(row))))

            // when
            val table = tableData(result, labelOf = dataset::labelOf)

            // then
            table.columns.map { it.label to it.numeric } shouldBe listOf("Entity" to false, "Last seen" to false, "Average" to true)
            table.rows shouldBe listOf(listOf("lamp", "10-27 12:30", "21.5"))
        }

        test("namesAndBucketsReadLikeWords") {
            // when and then
            listOf("attackRate_last", "ts", "peakInfected").map(::humanize) shouldBe listOf("Attack rate last", "Ts", "Peak infected")
            listOf("5m", "1h", "1d", "raw", "auto").map(::bucketText) shouldBe listOf("5 min", "1 h", "1 d", "All points", "Automatic")
        }

        test("valuesFormatByType") {
            // when and then
            JsonPrimitive(true).number() shouldBe 1.0
            JsonPrimitive(false).number() shouldBe 0.0
            JsonPrimitive("text").number().shouldBeNull()
            JsonNull.format() shouldBe ""
            JsonPrimitive(2.345).format(decimals = 1) shouldBe "2.3"
            JsonPrimitive("2026-10-27T12:30:00Z").format(zone = TimeZone.of("Europe/Warsaw")) shouldBe "10-27 13:30"
            buildJsonArray { add(JsonPrimitive(1)) }.format() shouldBe "[1]"
        }

        test("formattedValueCarriesTheUnit") {
            // when and then
            formatValue(21.456, WidgetOptions(decimals = 1), UnitDisplay("°C")) shouldBe "21.5 °C"
            formatValue(3.0, WidgetOptions(), UnitDisplay(null)) shouldBe "3"
        }

        test("thresholdPicksTheHighestReachedColor") {
            // given
            val thresholds = listOf(Threshold(50.0, "#FF0000"), Threshold(0.0, "#00FF00"), Threshold(20.0, "bad"))

            // when and then
            thresholdColor(10.0, thresholds) shouldBe Color(0xFF00FF00)
            thresholdColor(60.0, thresholds) shouldBe Color(0xFFFF0000)
            thresholdColor(30.0, thresholds).shouldBeNull()
            thresholdColor(-1.0, thresholds).shouldBeNull()
            parseColor("#12345").shouldBeNull()
        }

        test("shortTimeFallsBackOnUnparsableTimestamps") {
            // when and then
            "2026-10-27T12:30:99Z".shortTime() shouldBe "10-27 12:30"
            "today".shortTime() shouldBe "today"
        }

        test("remainingModelsRoundTrip") {
            // given
            val status = SourceStatus("erroring", rejections = listOf(Rejection("2026-10-27T12:00:00Z", "bad json", "{")))
            val query = Query("weather", measures = listOf(QueryMeasure("temp", "at_max", "hum", "peak")))
            val options = WidgetOptions(thresholds = listOf(Threshold(1.0, "#FFFFFF")))

            // when and then
            platformJson.decodeFromString<SourceStatus>(platformJson.encodeToString(status)) shouldBe status
            platformJson.decodeFromString<Query>(platformJson.encodeToString(query)) shouldBe query
            platformJson.decodeFromString<WidgetOptions>(platformJson.encodeToString(options)) shouldBe options
        }

        test("longNamesGiveWayToTheValuesInANarrowTable") {
            columnWidths(listOf(280.dp, 72.dp), listOf(false, true), 326.dp) shouldBe listOf(254.dp, 72.dp)
            columnWidths(listOf(100.dp, 100.dp), listOf(false, true), 400.dp) shouldBe listOf(200.dp, 200.dp)
            columnWidths(listOf(280.dp, 280.dp, 72.dp), listOf(false, false, true), 200.dp) shouldBe listOf(120.dp, 120.dp, 72.dp)
        }
    })
