package com.anjo.statisticsui.validation

import com.anjo.statisticsui.model.Channel
import com.anjo.statisticsui.model.Dashboard
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.Dimension
import com.anjo.statisticsui.model.Measure
import com.anjo.statisticsui.model.Query
import com.anjo.statisticsui.model.QueryMeasure
import com.anjo.statisticsui.model.Source
import com.anjo.statisticsui.model.Variable
import com.anjo.statisticsui.model.Widget
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.maps.shouldContainKey
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith

class ValidationTest :
    FunSpec({

        test("idsFollowTheBackendPattern") {
            idError("temp-sensors_2") shouldBe null
            idError("_x") shouldBe null
            idError("") shouldBe "Required"
            idError("2x") shouldStartWith "Letters"
            idError("a b") shouldStartWith "Letters"
            idError("a".repeat(63)) shouldBe null
            idError("a".repeat(64)) shouldStartWith "Letters"
            idError("home", existingIds = listOf("home")) shouldBe "Already exists"
            newDashboardErrors(" home ", listOf("home")) shouldBe mapOf("id" to "Already exists")
        }

        test("jsonMustParse") {
            jsonError("""{"a": 1}""") shouldBe null
            jsonError(" ") shouldBe "Required"
            jsonError("{nope") shouldStartWith "Not valid JSON"
        }

        test("positiveWholeNumbers") {
            positiveWholeNumber(" 50 ") shouldBe 50
            positiveWholeNumber("0") shouldBe null
            positiveWholeNumber("-1") shouldBe null
            positiveWholeNumber("1.5") shouldBe null
        }

        test("datasetNamesRetentionAndId") {
            // given
            val dataset = Dataset(id = "weather", measures = listOf(Measure("temp")), dimensions = listOf(Dimension("city")))

            // when and then
            datasetErrors(dataset, listOf("feels_like"), "", emptyList()).shouldBeEmpty()
            datasetErrors(dataset, emptyList(), "30", emptyList()).shouldBeEmpty()
            datasetErrors(dataset, emptyList(), "0", emptyList()) shouldContainKey "retention"
            datasetErrors(dataset, listOf("temp"), "", emptyList()) shouldBe mapOf("names" to "'temp' is declared more than once")
            datasetErrors(dataset, listOf("ts"), "", emptyList()) shouldBe mapOf("names" to "'ts' is reserved")
            datasetErrors(dataset.copy(measures = listOf(Measure("bad-name"))), emptyList(), "", emptyList()) shouldContainKey "names"
            datasetErrors(dataset, emptyList(), "", listOf("weather")) shouldBe mapOf("id" to "Already exists")
        }

        test("sourceNeedsDatasetRateAndMapping") {
            // given
            val source = Source(id = "station", dataset = "weather")

            // when and then
            sourceErrors(source, "50", "[]", emptyList()).shouldBeEmpty()
            sourceErrors(source.copy(dataset = ""), "0", "[{", emptyList()).keys shouldBe setOf("dataset", "rate", "mapping")
        }

        test("sourceChannelMirrorsTheBackendTypes") {
            // given
            val source = Source(id = "station", dataset = "weather")
            val withIdentity = """[{"identity":["id"],"vals":{"t":{"path":"t"}}}]"""

            // when and then
            sourceErrors(source.copy(channel = Channel("pubsub")), "50", withIdentity, emptyList()).shouldBeEmpty()
            sourceErrors(source.copy(channel = Channel("kafka")), "50", "[]", emptyList()) shouldBe
                mapOf("channel" to "One of push, pubsub")
        }

        test("pubsubSourceNeedsIdentityInEveryRuleLikeTheBackend") {
            // given
            val pubsub = Source(id = "station", dataset = "weather", channel = Channel("pubsub"))
            val missing = mapOf("mapping" to "A pubsub source needs at least one rule, each with identity")

            // when and then
            sourceErrors(pubsub, "50", "[]", emptyList()) shouldBe missing
            sourceErrors(pubsub, "50", """[{"identity":["id"]},{"vals":{}}]""", emptyList()) shouldBe missing
            sourceErrors(pubsub.copy(channel = Channel("push")), "50", "[]", emptyList()).shouldBeEmpty()
        }

        test("dimensionVariableNeedsNameDatasetAndDimension") {
            // given
            val complete = Variable("sensor", "dimension", dataset = "weather", dimension = "city")
            val incomplete = listOf(complete.copy(name = ""), complete.copy(dataset = null), complete.copy(dimension = null))

            // when and then
            dashboardErrors(Dashboard(id = "home", variables = listOf(complete))).shouldBeEmpty()
            incomplete.forEach { dashboardErrors(Dashboard(id = "home", variables = listOf(it))).keys shouldBe setOf("variables") }
        }

        test("dashboardRefreshVariablesAndWidgets") {
            // given
            val widget = Widget(id = "w1", type = "line", query = Query("weather", listOf(QueryMeasure("temp"))))

            // when and then
            Dashboard(id = "home", refreshSeconds = 5, widgets = listOf(widget)).let { dashboardErrors(it).shouldBeEmpty() }
            Dashboard(id = "home", refreshSeconds = null).let { dashboardErrors(it).shouldBeEmpty() }

            // given
            val invalid =
                Dashboard(
                    id = "home",
                    refreshSeconds = 4,
                    variables = listOf(Variable("a", "timeRange"), Variable("b", "timeRange")),
                    widgets = listOf(widget, widget),
                )

            // when and then
            dashboardErrors(invalid).keys shouldBe setOf("refresh", "variables", "widgets")
            dashboardErrors(Dashboard(id = "home", widgets = listOf(widget.copy(query = Query("weather"))))) shouldBe
                mapOf("widgets" to "Widget w1 needs at least one measure")
        }
    })
