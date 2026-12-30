package com.anjo.statisticsui

import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.Measure
import com.anjo.statisticsui.model.Query
import com.anjo.statisticsui.model.QueryResult
import com.anjo.statisticsui.model.Series
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.model.WidgetOptions
import com.anjo.statisticsui.ui.dashboard.sharedUnit
import com.anjo.statisticsui.ui.home.previewOf
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.JsonPrimitive

class PreviewTest :
    FunSpec({
        val dataset = Dataset(id = "weather", measures = listOf(Measure("temp", unit = "°C", label = "Temperature")))
        val chart = Widget("w1", type = "line", query = Query("weather"))

        fun rows(vararg points: Pair<String, Double>): QueryResult {
            val rows = points.map { (ts, v) -> listOf(JsonPrimitive(ts), JsonPrimitive(v)) }
            return QueryResult("1h", listOf(Series(columns = listOf("ts", "temp"), rows = rows)))
        }

        test("chartShowsTheNewestValueWithTheUnitOfItsMeasure") {
            val result = rows("2026-12-30T10:00:00Z" to 20.0, "2026-12-30T12:00:00Z" to 22.5, "2026-12-30T11:00:00Z" to 21.0)

            val preview = previewOf(chart, result, dataset, "metric")

            preview?.label shouldBe "Temperature"
            preview?.value shouldBe "22.5 °C"
            preview?.lines?.single()?.map { it.y } shouldBe listOf(20.0, 21.0, 22.5)
            previewOf(chart, result, dataset, "imperial")?.value shouldBe "72.5 °F"
        }

        test("numberWidgetHasNoLine") {
            val preview = previewOf(chart.copy(type = "stat"), rows("2026-12-30T10:00:00Z" to 20.0), dataset, "metric")

            preview?.value shouldBe "20 °C"
            preview?.lines shouldBe emptyList()
        }

        test("measuresWithDifferentUnitsHaveNoSharedUnit") {
            val mixed = Dataset(id = "weather", measures = listOf(Measure("temp", unit = "°C"), Measure("hum", unit = "%")))
            val both = QueryResult("1h", listOf(Series(columns = listOf("ts", "temp", "hum"), rows = emptyList())))

            chart.sharedUnit(both, mixed).shouldBeNull()
            chart.sharedUnit(rows(), mixed) shouldBe "°C"
            chart.copy(options = WidgetOptions(unit = "K")).sharedUnit(both, mixed) shouldBe "K"
        }

        test("emptyResultHasNoPreview") {
            previewOf(chart, rows(), dataset, "metric").shouldBeNull()
        }
    })
