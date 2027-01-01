package com.anjo.statisticsui.ui

import com.anjo.statisticsui.FakeBackend
import com.anjo.statisticsui.api.ApiException
import com.anjo.statisticsui.model.Dashboard
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.DefinitionSummary
import com.anjo.statisticsui.model.Dimension
import com.anjo.statisticsui.model.DimensionValue
import com.anjo.statisticsui.model.EDITOR
import com.anjo.statisticsui.model.Measure
import com.anjo.statisticsui.model.Prefs
import com.anjo.statisticsui.model.Query
import com.anjo.statisticsui.model.QueryMeasure
import com.anjo.statisticsui.model.QueryResult
import com.anjo.statisticsui.model.Series
import com.anjo.statisticsui.model.TimeRange
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.model.Variable
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.model.WidgetView
import com.anjo.statisticsui.settle
import com.anjo.statisticsui.stateScope
import com.anjo.statisticsui.ui.dashboard.DashboardEditorState
import com.anjo.statisticsui.ui.dashboard.DashboardState
import com.anjo.statisticsui.ui.dashboard.NewDashboardState
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class DashboardStatesTest :
    FunSpec({

        val measures = listOf(QueryMeasure("temp"))
        val temp = Widget(id = "temp", type = "line", query = Query("weather", measures, filter = mapOf("city" to listOf("\$city"))))
        val hum = Widget(id = "hum", type = "stat", query = Query("weather", measures, bucket = "\$bucket"))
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
                widgets = listOf(temp, hum),
            )
        val result =
            QueryResult("1h", listOf(Series(columns = listOf("ts", "temp"), rows = listOf(listOf(JsonPrimitive("t"), JsonPrimitive(1))))))

        fun FakeBackend.weather() {
            reply("dashboards/d1", dashboard)
            reply("datasets/weather/dimensions/city/values", listOf(DimensionValue("Krakow", "2026-01-01", "2026-02-01", 3)))
        }

        test("loadResolvesVariableValuesAndRange") {
            // given
            val backend = FakeBackend()
            backend.weather()
            val state = DashboardState("d1", backend.api, backend.session, stateScope())

            // when
            state.load()

            // then
            state.dashboard shouldBe dashboard
            state.values shouldBe mapOf("city" to listOf("Krakow"), "bucket" to listOf("1h"))
            state.range shouldBe 7.days
            backend.sent(HttpMethod.Get, "datasets/weather/dimensions/city/values").single().parameters["limit"] shouldBe "1"
        }

        test("loadErrorIsShown") {
            // given
            val backend = FakeBackend()
            backend.fail("dashboards/d1", HttpStatusCode.Forbidden, "Not shared with you")
            val state = DashboardState("d1", backend.api, backend.session, stateScope())

            // when
            state.load()

            // then
            state.error shouldBe "Not shared with you"
            state.dashboard.shouldBeNull()
        }

        test("queriesRunOncePerWidgetWithResolvedVariables") {
            // given
            val backend = FakeBackend()
            backend.weather()
            backend.reply("query", result, HttpMethod.Post)
            val state = DashboardState("d1", backend.api, backend.session, stateScope())
            state.load()

            // when
            state.runQueries()

            // then
            state.results.keys shouldBe setOf("temp", "hum")
            state.results["temp"]?.getOrNull() shouldBe result
            val bodies = backend.sent(HttpMethod.Post, "query").map { it.body }
            bodies.any { "\"city\":[\"Krakow\"]" in it } shouldBe true
            bodies.any { "\"bucket\":\"1h\"" in it } shouldBe true
        }

        test("failedQueryIsKeptPerWidget") {
            // given
            val backend = FakeBackend()
            backend.weather()
            backend.fail("query", HttpStatusCode.BadRequest, "Unknown measure", HttpMethod.Post)
            val state = DashboardState("d1", backend.api, backend.session, stateScope())
            state.load()

            // when
            state.runQueries()

            // then
            (state.results["hum"]?.exceptionOrNull() as ApiException).status shouldBe 400
        }

        test("editingPausesQueriesAndSavingKeepsDeclaredValues") {
            // given
            val backend = FakeBackend()
            backend.weather()
            backend.ok("dashboards/d1", HttpMethod.Put)
            val state = DashboardState("d1", backend.api, backend.session, stateScope())
            state.load()
            state.select("city", listOf("Gdansk"))
            state.editing = true

            // when
            state.runQueries()

            // then
            backend.sent(HttpMethod.Post, "query").shouldBeEmpty()

            // when
            state.save(dashboard.copy(variables = dashboard.variables.take(1)))

            // then
            state.editing shouldBe false
            state.values shouldBe mapOf("city" to listOf("Gdansk"))
            state.dashboard?.variables?.size shouldBe 1
        }

        test("zoomAndResolutionConcernOneWidgetUntilTheRangeChanges") {
            // given
            val backend = FakeBackend()
            backend.weather()
            backend.reply("query", result, HttpMethod.Post)
            val scope = stateScope()
            val state = DashboardState("d1", backend.api, backend.session, scope)
            state.load()
            val zoom = TimeRange(Instant.parse("2026-12-31T10:00:00Z"), Instant.parse("2026-12-31T11:00:00Z"))

            // when
            state.look(temp, WidgetView(zoom, "1m"))
            scope.settle()

            // then
            val zoomed = backend.sent(HttpMethod.Post, "query").single().body
            zoomed shouldContain "\"from\":\"2026-12-31T10:00:00Z\",\"to\":\"2026-12-31T11:00:00Z\",\"bucket\":\"1m\""
            state.viewOf("hum") shouldBe WidgetView()

            // when
            state.showLast(7.days)
            scope.settle()

            // then
            state.viewOf("temp") shouldBe WidgetView(bucket = "1m")
            backend.sent(HttpMethod.Post, "query").size shouldBe 2
        }

        test("changedVariableForgetsItsOldValue") {
            // given
            val backend = FakeBackend()
            backend.weather()
            backend.reply("datasets/weather/dimensions/country/values", listOf(DimensionValue("Poland", "2026-01-01", "2026-02-01", 3)))
            backend.ok("dashboards/d1", HttpMethod.Put)
            val state = DashboardState("d1", backend.api, backend.session, stateScope())
            state.load()

            // when
            state.save(dashboard.copy(variables = listOf(Variable("city", "dimension", dataset = "weather", dimension = "country"))))

            // then
            state.values shouldBe mapOf("city" to listOf("Poland"))
        }

        test("deletingTheHomeDashboardClearsThePreference") {
            // given
            val backend = FakeBackend()
            val prefs = Prefs(homeDashboard = "d1")
            val user = User(sub = "ann", role = EDITOR, prefs = prefs)
            backend.session.signIn("t1", user)
            backend.ok("dashboards/d1", HttpMethod.Delete)
            backend.reply("me/prefs", user.copy(prefs = Prefs()), HttpMethod.Put)
            val scope = stateScope()
            val state = DashboardState("d1", backend.api, backend.session, scope)
            var deleted = false

            // when
            state.delete { deleted = true }
            scope.settle()

            // then
            deleted shouldBe true
            backend.sent(HttpMethod.Delete, "dashboards/d1").size shouldBe 1
            backend.session.user?.prefs shouldBe Prefs()
        }

        test("failedDeleteKeepsTheDashboardAndShowsTheError") {
            // given
            val backend = FakeBackend()
            backend.fail("dashboards/d1", HttpStatusCode.Forbidden, "Only the owner can delete", HttpMethod.Delete)
            val scope = stateScope()
            val state = DashboardState("d1", backend.api, backend.session, scope)
            var deleted = false

            // when
            state.delete { deleted = true }
            scope.settle()

            // then
            deleted shouldBe false
            state.error shouldBe "Only the owner can delete"
        }

        test("editorLoadsDatasetsTeamsAndShares") {
            // given
            val backend = FakeBackend()
            backend.reply("datasets", listOf(DefinitionSummary("weather")))
            backend.json("dashboards/d1/shares", """{"groups":["statistics-team-old"]}""")
            backend.reply("datasets/weather", Dataset(id = "weather"))
            val state = DashboardEditorState(dashboard, listOf("statistics-team-family"), backend.api, stateScope())

            // when
            state.load()
            state.loadDatasets(setOf("weather", "gone"))

            // then
            state.datasetIds shouldBe listOf("weather")
            state.teams shouldBe setOf("statistics-team-family", "statistics-team-old")
            state.shared shouldBe setOf("statistics-team-old")
            state.datasets.keys shouldBe setOf("weather")
            state.error shouldBe "No reply for datasets/gone"
            state.referencedDatasets shouldBe setOf("weather")
        }

        test("newWidgetStartsWithAMeasureAndFollowsTheVariable") {
            // given
            val backend = FakeBackend()
            val weather = Dataset(id = "weather", measures = listOf(Measure("temp")), dimensions = listOf(Dimension("city")))
            backend.reply("datasets", listOf(DefinitionSummary("weather")))
            backend.json("dashboards/d1/shares", """{"groups":[]}""")
            backend.reply("datasets/weather", weather)
            val state = DashboardEditorState(dashboard.copy(widgets = emptyList()), emptyList(), backend.api, stateScope())
            state.load()

            // when
            state.addWidget()

            // then
            state.dashboard.widgets
                .single()
                .query shouldBe Query("weather", measures, filter = mapOf("city" to listOf("\$city")), groupBy = listOf("city"))
        }

        test("editorEditsWidgets") {
            // given
            val state =
                DashboardEditorState(
                    dashboard.copy(widgets = listOf(temp)),
                    listOf("statistics-team-family"),
                    FakeBackend().api,
                    stateScope(),
                )

            // when
            state.addWidget()

            // then
            state.dashboard.widgets.map { it.id } shouldBe listOf("temp", "w1")
            state.expandedWidget shouldBe 1

            // when
            state.moveWidget(1, 0)
            state.updateWidget(1, temp.copy(title = "Temperature"))

            // then
            state.dashboard.widgets.map { it.id } shouldBe listOf("w1", "temp")
            state.dashboard.widgets[1].title shouldBe "Temperature"
            state.expandedWidget shouldBe 0

            // when
            state.toggleWidget(0)
            state.removeWidget(1)

            // then
            state.expandedWidget.shouldBeNull()
            state.dashboard.widgets.map { it.id } shouldBe listOf("w1")
        }

        test("editorValidatesThenSavesSharesAndDashboard") {
            // given
            val backend = FakeBackend()
            backend.ok("dashboards/d1/shares", HttpMethod.Put)
            val scope = stateScope()
            val state = DashboardEditorState(dashboard.copy(refreshSeconds = 1), listOf("statistics-team-family"), backend.api, scope)
            val saved = mutableListOf<Dashboard>()

            // when
            state.save { saved += it }
            scope.settle()

            // then
            state.errors shouldBe mapOf("refresh" to "Empty or at least 5")
            saved.shouldBeEmpty()

            // when
            state.dashboard = state.dashboard.copy(refreshSeconds = 30, visibility = "groups")
            state.toggleShare("statistics-team-3")
            state.toggleShare("statistics-team-4")
            state.toggleShare("statistics-team-3")
            state.save { saved += it }
            scope.settle()

            // then
            saved.single().refreshSeconds shouldBe 30
            backend.sent(HttpMethod.Put, "dashboards/d1/shares").single().body shouldBe """{"groups":["statistics-team-4"]}"""
        }

        test("editorShowsSaveErrors") {
            // given
            val scope = stateScope()
            val state = DashboardEditorState(dashboard, listOf("statistics-team-family"), FakeBackend().api, scope)

            // when
            state.save { error("Dashboard changed meanwhile") }
            scope.settle()

            // then
            state.error shouldBe "Dashboard changed meanwhile"
        }

        test("newDashboardValidatesThenCreates") {
            // given
            val backend = FakeBackend()
            backend.ok("dashboards/energy", HttpMethod.Put)
            val scope = stateScope()
            val state = NewDashboardState(listOf("d1"), backend.api, scope)
            var created: String? = null

            // when
            state.id = "d1"
            state.create { created = it }

            // then
            state.errors shouldBe mapOf("id" to "Already exists")

            // when
            state.id = " energy "
            state.title = " Energy "
            state.create { created = it }
            scope.settle()

            // then
            created shouldBe "energy"
            backend.sent(HttpMethod.Put, "dashboards/energy").single().body shouldContain "\"title\":\"Energy\""
        }

        test("newDashboardShowsServerErrors") {
            // given
            val backend = FakeBackend()
            backend.fail("dashboards/energy", HttpStatusCode.Forbidden, "Editors only", HttpMethod.Put)
            val scope = stateScope()
            val state = NewDashboardState(emptyList(), backend.api, scope)
            state.id = "energy"

            // when
            state.create {}
            scope.settle()

            // then
            state.error shouldBe "Editors only"
        }
    })
