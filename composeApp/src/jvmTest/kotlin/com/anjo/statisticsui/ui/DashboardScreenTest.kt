package com.anjo.statisticsui.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.dragAndDrop
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.navigation.compose.rememberNavController
import com.anjo.statisticsui.FakeBackend
import com.anjo.statisticsui.i18n.English
import com.anjo.statisticsui.model.Dashboard
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.DefinitionSummary
import com.anjo.statisticsui.model.Dimension
import com.anjo.statisticsui.model.DimensionValue
import com.anjo.statisticsui.model.EDITOR
import com.anjo.statisticsui.model.Measure
import com.anjo.statisticsui.model.Query
import com.anjo.statisticsui.model.QueryMeasure
import com.anjo.statisticsui.model.QueryResult
import com.anjo.statisticsui.model.Series
import com.anjo.statisticsui.model.Threshold
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.model.Variable
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.model.WidgetOptions
import com.anjo.statisticsui.ui.dashboard.DashboardScreen
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.JsonPrimitive

@OptIn(ExperimentalTestApi::class)
class DashboardScreenTest :
    FunSpec({

        val ann =
            User(
                sub = "ann",
                email = "ann@example.com",
                name = "Ann",
                role = EDITOR,
                teams = listOf("statistics-team-family", "statistics-team-work"),
            )
        val query = Query("weather", listOf(QueryMeasure("temp")), filter = mapOf("city" to listOf("\$city")), bucket = "\$bucket")
        val thresholds = listOf(Threshold(0.0, "#00FF00"), Threshold(21.0, "#FF0000"))
        val dashboard =
            Dashboard(
                id = "d1",
                title = "Weather",
                variables =
                    listOf(
                        Variable("city", "dimension", dataset = "weather", dimension = "city"),
                        Variable("bucket", "bucket", options = listOf("1h", "1d")),
                        Variable("range", "timeRange", default = "P7D"),
                    ),
                widgets =
                    listOf(
                        Widget("temp", "Temp in \$city", "line", w = 12, query = query),
                        Widget("area", "", "area", w = 4, query = query, options = WidgetOptions(colors = mapOf("temp" to "#123456"))),
                        Widget("bar", "", "bar", w = 4, query = query, options = WidgetOptions(min = -5.0, max = 40.0)),
                        Widget("stat", "", "stat", w = 4, query = query, options = WidgetOptions(unit = "°C", thresholds = thresholds)),
                        Widget("gauge", "", "gauge", query = query, options = WidgetOptions(decimals = 1, thresholds = thresholds)),
                        Widget("table", "", "table", query = query),
                        Widget("pie", "", "pie", query = query),
                    ),
            )
        val result =
            QueryResult(
                "1h",
                listOf(
                    Series(
                        mapOf("city" to "Krakow"),
                        listOf("ts", "temp"),
                        listOf(
                            listOf(JsonPrimitive("2026-10-27T10:00:00Z"), JsonPrimitive(20)),
                            listOf(JsonPrimitive("2026-10-27T11:00:00Z"), JsonPrimitive(22.5)),
                        ),
                    ),
                ),
            )

        val krakow = DimensionValue("Krakow", "2026-01-01T00:00:00Z", "2026-02-01T00:00:00Z", 3)
        val gdansk = DimensionValue("Gdansk", "2026-01-01T00:00:00Z", "2026-02-01T00:00:00Z", 5)

        fun FakeBackend.weather() {
            session.signIn("t1", ann)
            reply("dashboards/d1", dashboard.copy(canEdit = true))
            reply("datasets/weather/dimensions/city/values", listOf(krakow))
            reply("query", result, HttpMethod.Post)
        }

        test("widgetsRenderEveryType") {
            uiTest(Size(1400f, 1000f)) {
                // given
                val backend = FakeBackend()
                backend.weather()

                // when
                show(backend) { DashboardScreen("d1", rememberNavController()) }

                // then
                awaitText("Temp in Krakow")
                awaitText("Krakow")
                awaitText("22.5 °C")
                awaitText("22.5")
                awaitText("Widget type 'pie' is not supported yet")
                awaitText("Every 1 h")
                awaitText("Krakow")
                awaitText("City")
            }
        }

        test("cutDataIsAnnounced") {
            uiTest(Size(1400f, 1000f)) {
                // given
                val backend = FakeBackend()
                backend.weather()
                val rows = listOf(listOf(JsonPrimitive("2026-12-30T10:00:00Z"), JsonPrimitive(1)))
                val cut = QueryResult("1h", listOf(Series(columns = listOf("ts", "temp"), rows = rows)), truncated = true)
                backend.reply("query", cut, HttpMethod.Post)

                // when
                show(backend) { DashboardScreen("d1", rememberNavController()) }

                // then
                awaitText(English.truncated)
            }
        }

        test("variablesAndRangeRerunQueries") {
            uiTest(Size(1400f, 1000f)) {
                // given
                val backend = FakeBackend()
                backend.weather()
                show(backend) { DashboardScreen("d1", rememberNavController()) }
                awaitText("Krakow")
                backend.reply("datasets/weather/dimensions/city/values", listOf(krakow, gdansk))

                // when
                click("City")
                awaitText("Gdansk")
                type("Search", "Gd")

                // then
                waitUntil(timeoutMillis = WAIT_MILLIS) {
                    backend.sent(HttpMethod.Get, "datasets/weather/dimensions/city/values").any { it.parameters["search"] == "Gd" }
                }

                // when
                click("Gdansk")

                // then
                awaitText("Temp in Gdansk")

                // when
                pick("Resolution", "1 d")
                click("1 hour")

                // then
                waitUntil(timeoutMillis = WAIT_MILLIS) { backend.sent(HttpMethod.Post, "query").any { "\"bucket\":\"1d\"" in it.body } }
            }
        }

        test("widgetErrorsAndEmptyResults") {
            uiTest(Size(400f, 900f)) {
                // given
                val backend = FakeBackend()
                backend.weather()
                backend.fail("query", HttpStatusCode.BadRequest, "Unknown measure hum", HttpMethod.Post)

                // when
                show(backend) { DashboardScreen("d1", rememberNavController()) }

                // then
                awaitText("Missing data definition")
                awaitText("Unknown measure hum")

                // when
                backend.reply(
                    "query",
                    QueryResult(series = listOf(Series(columns = listOf("ts", "temp"), rows = emptyList()))),
                    HttpMethod.Post,
                )
                pick("Time range", "1 hour")

                // then
                awaitText("No data in range")

                // when
                backend.fail("query", HttpStatusCode.InternalServerError, "Database down", HttpMethod.Post)
                pick("Time range", "30 days")

                // then
                awaitText("Database down")
            }
        }

        test("readOnlyDashboardHasNoEditButton") {
            uiTest(Size(1400f, 1000f)) {
                // given
                val backend = FakeBackend()
                backend.weather()
                backend.reply("dashboards/d1", dashboard)

                // when
                show(backend) { DashboardScreen("d1", rememberNavController()) }
                awaitText("Temp in Krakow")

                // then
                onAllNodes(hasText("Edit dashboard")).fetchSemanticsNodes().size shouldBe 0
            }
        }

        test("draggingTheCornerResizesAndSaves") {
            listOf(true, false).forEach { canEdit ->
                uiTest(Size(1400f, 1000f)) {
                    // given
                    val backend = FakeBackend()
                    backend.weather()
                    backend.reply("dashboards/d1", dashboard.copy(widgets = dashboard.widgets.take(1), canEdit = canEdit))
                    backend.ok("dashboards/d1", HttpMethod.Put)
                    show(backend) { DashboardScreen("d1", rememberNavController()) }
                    awaitText("Temp in Krakow")
                    val handle = onNodeWithContentDescription(English.resize)
                    val before = handle.fetchSemanticsNode().positionInRoot

                    // when
                    handle.performMouseInput { dragAndDrop(center, center + Offset(-650f, 200f)) }

                    // then
                    waitUntil(timeoutMillis = WAIT_MILLIS) { handle.fetchSemanticsNode().positionInRoot.y > before.y + 150f }
                    (handle.fetchSemanticsNode().positionInRoot.x < before.x - 500f) shouldBe true
                    waitForIdle()
                    val saved = backend.sent(HttpMethod.Put, "dashboards/d1").map { it.body }
                    saved.size shouldBe if (canEdit) 1 else 0
                    saved.forEach { it shouldContain "\"w\":6,\"h\":5" }
                }
            }
        }

        test("draggingATileSwapsTheOrderAndSelectingZooms") {
            uiTest(Size(1400f, 1000f)) {
                // given
                val backend = FakeBackend()
                backend.weather()
                val widgets = listOf(dashboard.widgets[0], dashboard.widgets[1].copy(title = "Second", w = 12))
                backend.reply("dashboards/d1", dashboard.copy(widgets = widgets, canEdit = true))
                backend.ok("dashboards/d1", HttpMethod.Put)
                show(backend) { DashboardScreen("d1", rememberNavController()) }
                awaitText("Temp in Krakow")

                // when
                onAllNodesWithContentDescription(English.move)[1].performMouseInput { dragAndDrop(center, center + Offset(0f, -300f)) }

                // then
                waitUntil(timeoutMillis = WAIT_MILLIS) { backend.sent(HttpMethod.Put, "dashboards/d1").isNotEmpty() }
                val saved = backend.sent(HttpMethod.Put, "dashboards/d1").single().body
                (saved.indexOf("\"id\":\"area\"") < saved.indexOf("\"id\":\"temp\"")) shouldBe true

                // when
                waitForIdle()
                onAllNodesWithContentDescription(English.move)[0].performMouseInput { dragAndDrop(center, center + Offset(0f, 450f)) }

                // then
                waitUntil(timeoutMillis = WAIT_MILLIS) { backend.sent(HttpMethod.Put, "dashboards/d1").size == 2 }
                val back = backend.sent(HttpMethod.Put, "dashboards/d1").last().body
                (back.indexOf("\"id\":\"temp\"") < back.indexOf("\"id\":\"area\"")) shouldBe true

                // when
                waitForIdle()
                onAllNodesWithContentDescription(" – 22", substring = true)[0]
                    .performMouseInput { dragAndDrop(Offset(width * 0.3f, height / 2f), Offset(width * 0.6f, height / 2f)) }

                // then
                awaitText(English.showWholeRange)

                // when
                click(English.showWholeRange)

                // then
                waitUntil(timeoutMillis = WAIT_MILLIS) {
                    onAllNodes(hasText(English.showWholeRange)).fetchSemanticsNodes().isEmpty()
                }

                // when
                onAllNodes(hasText("Every 1 h"))[0].performClick()
                click("10 min")

                // then
                waitUntil(timeoutMillis = WAIT_MILLIS) { backend.sent(HttpMethod.Post, "query").any { "\"bucket\":\"10m\"" in it.body } }
            }
        }

        test("deleteAsksFirst") {
            uiTest(Size(1400f, 1000f)) {
                // given
                val backend = FakeBackend()
                backend.weather()
                backend.ok("dashboards/d1", HttpMethod.Delete)
                show(backend) { DashboardScreen("d1", rememberNavController()) }
                awaitText("Temp in Krakow")

                // when
                onAllNodesWithContentDescription("Delete dashboard")[0].performClick()
                awaitText("Delete dashboard Weather?")
                click("Cancel")

                // then
                backend.sent(HttpMethod.Delete, "dashboards/d1").size shouldBe 0

                // when
                onAllNodesWithContentDescription("Delete dashboard")[0].performClick()
                awaitText("Delete dashboard Weather?")
                click("Delete")

                // then
                waitUntil(timeoutMillis = WAIT_MILLIS) { backend.sent(HttpMethod.Delete, "dashboards/d1").size == 1 }
            }
        }

        test("missingDashboardShowsTheError") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.session.signIn("t1", ann)
                backend.fail("dashboards/gone", HttpStatusCode.NotFound, "No dashboard gone")

                // when
                show(backend) { DashboardScreen("gone", rememberNavController()) }

                // then
                awaitText("No dashboard gone")
            }
        }

        test("deletedWidgetComesBackWithUndo") {
            uiTest(Size(1400f, 1000f)) {
                // given
                val backend = FakeBackend()
                backend.weather()
                backend.reply("dashboards/d1", dashboard.copy(widgets = dashboard.widgets.take(2), canEdit = true))
                backend.json("dashboards/d1/shares", """{"groups":[]}""")
                show(backend) { DashboardScreen("d1", rememberNavController()) }
                awaitText("Edit dashboard")
                click("Edit dashboard")

                // when
                onAllNodesWithContentDescription("Delete")[0].reveal().performClick()

                // then
                awaitText("Deleted Temp in \$city")

                // when
                click("Undo")

                // then
                awaitText("Temp in \$city", substring = true)
                onAllNodes(hasText("Deleted Temp in \$city")).fetchSemanticsNodes().size shouldBe 0
            }
        }

        test("editorChangesSettingsWidgetsAndSharing") {
            uiTest(Size(1400f, 1400f)) {
                // given
                val backend = FakeBackend()
                backend.weather()
                backend.reply("datasets", listOf(DefinitionSummary("weather")))
                backend.json("dashboards/d1/shares", """{"groups":[]}""")
                backend.reply(
                    "datasets/weather",
                    Dataset(
                        id = "weather",
                        measures = listOf(Measure("temp"), Measure("hum")),
                        dimensions = listOf(Dimension("city")),
                        calculated = mapOf("feels" to "temp - 2"),
                    ),
                )
                backend.ok("dashboards/d1/shares", HttpMethod.Put)
                backend.ok("dashboards/d1", HttpMethod.Put)
                show(backend) { DashboardScreen("d1", rememberNavController()) }
                awaitText("Temp in Krakow")

                // when
                click("Edit dashboard")
                click("Cancel")
                click("Edit dashboard")
                awaitText("Save dashboard")
                type("Title", "Weather now")
                type("Refresh every (seconds) (optional)", "2")
                click("Save dashboard")

                // then
                awaitText("Empty or at least 5")

                // when
                type("Refresh every (seconds) (optional)", "30")
                pick("Visible to", "Selected teams")
                click("family")
                click("Add variable")
                type("Name", "site")
                pick("Type", "Resolution")
                type("Options", "raw, 1m")
                pick("Default", "1 min")
                click("Add widget")
                type("Title", "Humidity", index = 1)
                pick("Type", "Gauge", index = 1)
                click("Add measure")
                pick("Aggregation", "At maximum")
                pick("By measure", "hum")
                type("Alias (optional)", "peak")
                click("city: \$city")
                type("Values", "Krakow, \$city")
                type("Unit (optional)", "%")
                type("Decimals (optional)", "1")
                type("Min (optional)", "0")
                type("Max (optional)", "100")
                click("Add color")
                type("Series or measure", "peak")
                click("Add threshold")
                type("From value", "80")
                onAllNodesWithContentDescription("Move up").onLast().reveal().performClick()
                onAllNodesWithContentDescription("Move down")[0].reveal().performClick()
                onAllNodesWithContentDescription("Delete").onLast().reveal().performClick()
                click("Save dashboard")

                // then
                waitUntil(timeoutMillis = WAIT_MILLIS) { backend.sent(HttpMethod.Put, "dashboards/d1").isNotEmpty() }
                backend.sent(HttpMethod.Put, "dashboards/d1/shares").single().body shouldContain "[\"statistics-team-family\"]"
                val saved = backend.sent(HttpMethod.Put, "dashboards/d1").single().body
                saved shouldContain "\"title\":\"Weather now\""
                saved shouldContain "\"refreshSeconds\":30"
                saved shouldContain "\"options\":[\"raw\",\"1m\"]"
                saved shouldContain "\"title\":\"Humidity\""
                saved shouldContain "\"agg\":\"at_max\""
                saved shouldContain "\"groupBy\":[\"city\"]"
                saved shouldContain "\"thresholds\":[{\"value\":80.0"
                awaitText("Edit dashboard")
            }
        }
    })
