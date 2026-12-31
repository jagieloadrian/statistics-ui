package com.anjo.statisticsui.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.unit.Density
import androidx.navigation.compose.rememberNavController
import com.anjo.statisticsui.FakeBackend
import com.anjo.statisticsui.i18n.English
import com.anjo.statisticsui.i18n.Polish
import com.anjo.statisticsui.i18n.Strings
import com.anjo.statisticsui.model.ADMIN
import com.anjo.statisticsui.model.AuthConfig
import com.anjo.statisticsui.model.Counts
import com.anjo.statisticsui.model.Dashboard
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.DefinitionSummary
import com.anjo.statisticsui.model.DimensionValue
import com.anjo.statisticsui.model.EDITOR
import com.anjo.statisticsui.model.FieldSpec
import com.anjo.statisticsui.model.Measure
import com.anjo.statisticsui.model.OidcInfo
import com.anjo.statisticsui.model.Prefs
import com.anjo.statisticsui.model.Query
import com.anjo.statisticsui.model.QueryResult
import com.anjo.statisticsui.model.Rule
import com.anjo.statisticsui.model.Series
import com.anjo.statisticsui.model.Source
import com.anjo.statisticsui.model.SourceStatus
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.model.Variable
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.model.WidgetOptions
import com.anjo.statisticsui.navigation.AppShell
import com.anjo.statisticsui.navigation.NavGraph
import com.anjo.statisticsui.ui.account.AccountScreen
import com.anjo.statisticsui.ui.admin.DatasetsScreen
import com.anjo.statisticsui.ui.admin.SourcesScreen
import com.anjo.statisticsui.ui.common.LocalPrefs
import com.anjo.statisticsui.ui.dashboard.DashboardScreen
import com.anjo.statisticsui.ui.login.LoginScreen
import com.anjo.statisticsui.ui.theme.PreviewTheme
import io.kotest.core.spec.style.FunSpec
import io.ktor.http.HttpMethod
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.sin
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

private val PHONE = Size(390f, 844f)
private val DESKTOP = Size(1440f, 900f)
private val FOLDER = File("build/screenshots")

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.save(name: String) {
    FOLDER.mkdirs()
    val roots = onAllNodes(isRoot())
    ImageIO.write(roots[roots.fetchSemanticsNodes().lastIndex].captureToImage().toAwtImage(), "png", File(FOLDER, "$name.png"))
}

@OptIn(ExperimentalTestApi::class)
private suspend fun shoot(
    name: String,
    backend: FakeBackend,
    content: @Composable () -> Unit,
    language: Strings = English,
    fontScale: Float = 1f,
    ready: ComposeUiTest.() -> Unit,
) = listOf("phone" to PHONE, "desktop" to DESKTOP).forEach { (device, size) ->
    listOf(false, true).forEach { dark ->
        uiTest(size) {
            show(backend, language) {
                CompositionLocalProvider(
                    LocalPrefs provides Prefs(timeZone = "Europe/Warsaw"),
                    LocalDensity provides Density(LocalDensity.current.density, fontScale),
                ) { PreviewTheme(dark, content) }
            }
            ready()
            waitForIdle()
            save("$name-$device-${if (dark) "dark" else "light"}")
        }
    }
}

@OptIn(ExperimentalTestApi::class)
class ScreenshotsTest :
    FunSpec({

        val ann = User(sub = "ann", email = "ann@example.com", name = "Ann", role = EDITOR, teams = listOf("statistics-team-family"))
        val start = Instant.parse("2026-12-29T17:00:00Z")
        val hours = (0..23) - (9..13).toSet()
        val climate =
            QueryResult(
                "1h",
                listOf(
                    Series(
                        columns = listOf("ts", "temperature", "humidity"),
                        rows =
                            hours.map {
                                listOf(
                                    JsonPrimitive((start + it.hours).toString()),
                                    JsonPrimitive(50 + 6 * sin(it / 2.0)),
                                    JsonPrimitive(42 + sin(it / 3.0)),
                                )
                            },
                    ),
                ),
            )
        val query = Query("climate")
        val charts =
            Dashboard(
                id = "charts",
                title = "Temperature",
                widgets =
                    listOf(
                        Widget("line", "Living room", "line", w = 12, h = 4, query = query),
                        Widget("area", "Area", "area", w = 6, h = 3, query = query, options = WidgetOptions(unit = "%")),
                        Widget("bar", "Bars", "bar", w = 6, h = 3, query = query),
                    ),
                canEdit = true,
            )

        test("charts") {
            // given
            val backend = FakeBackend()
            backend.session.signIn("t1", ann)
            backend.reply("dashboards/charts", charts)
            backend.reply("query", climate, HttpMethod.Post)

            // when and then
            shoot("charts", backend, { DashboardScreen("charts", rememberNavController()) }) {
                awaitText("Temperature")
                waitUntil(timeoutMillis = WAIT_MILLIS) {
                    onAllNodes(hasContentDescription("Temperature", substring = true)).fetchSemanticsNodes().size == 3
                }
                onAllNodes(hasContentDescription("Temperature", substring = true))[0]
                    .performMouseInput { moveTo(Offset(width * 0.3f, height / 2f)) }
                awaitText("12-30 ", substring = true)
            }
        }

        test("shell") {
            // given
            val backend = FakeBackend()
            backend.reply("auth/config", AuthConfig())
            backend.reply("me", ann.copy(role = ADMIN))
            val names = listOf("Epidemic runs", "Home Assistant", "Temperature")
            backend.reply("dashboards", names.map { DefinitionSummary(it.lowercase().replace(' ', '-'), it) })
            backend.reply("dashboards/temperature", charts)
            backend.reply("dashboards/home-assistant", charts.copy(widgets = charts.widgets.drop(1)))
            backend.reply("datasets/climate", Dataset(id = "climate", measures = listOf(Measure("temperature", unit = "°C"))))
            backend.reply("query", climate, HttpMethod.Post)
            backend.reply("sources", listOf("pico", "ha", "lab").map { DefinitionSummary(it) })
            listOf("pico" to "receiving", "ha" to "receiving", "lab" to "silent").forEach { (id, state) ->
                backend.reply("sources/$id/status", SourceStatus(state))
            }

            // when and then
            shoot("shell", backend, { NavGraph(rememberNavController()) }) {
                awaitText("Receiving: 2")
                awaitText("44.75 °C")
            }
            shoot("shell-large-text", backend, { NavGraph(rememberNavController()) }, fontScale = 2f) { awaitText("Receiving: 2") }
        }

        test("login") {
            // given
            val backend = FakeBackend()
            backend.reply("auth/config", AuthConfig(oidc = OidcInfo("https://idp.test", "ui", "openid")))

            // when and then
            shoot("login", backend, { LoginScreen({}) }, Polish) {
                waitUntil(timeoutMillis = WAIT_MILLIS) { onAllNodes(isHeading()).fetchSemanticsNodes().isNotEmpty() }
                awaitText("Zaloguj się przez Authentik")
            }
        }

        test("forms") {
            // given
            val backend = FakeBackend()
            backend.session.signIn("t1", ann.copy(role = ADMIN))
            backend.reply("auth/config", AuthConfig())
            backend.reply("dashboards", listOf(DefinitionSummary("charts")))
            backend.reply("dashboards/charts", charts.copy(variables = listOf(Variable("bucket", "bucket", options = listOf("raw", "1h")))))
            backend.json("dashboards/charts/shares", """{"groups":[]}""")
            backend.reply("query", climate, HttpMethod.Post)
            backend.reply(
                "datasets",
                listOf(DefinitionSummary("climate", "Climate"), DefinitionSummary("home", "Home Assistant statistics")),
            )
            val measures = listOf(Measure("temperature", unit = "°C", label = "Temperature"), Measure("humidity", unit = "%"))
            backend.reply("datasets/climate", Dataset(id = "climate", label = "Climate", measures = measures))
            val fields = listOf("temperature", "humidity").associateWith { FieldSpec(path = "vals.$it") }
            val pico = Source(id = "pico", label = "Living room Pico", dataset = "climate", mapping = listOf(Rule(vals = fields)))
            backend.reply(
                "sources",
                listOf(DefinitionSummary("pico", "Living room Pico"), DefinitionSummary("ha", "Home Assistant (mon-home-ass)")),
            )
            backend.reply("sources/pico", pico)
            backend.reply("sources/pico/status", SourceStatus("receiving", "2026-12-30T12:00:00Z", Counts(60, 1440), Counts(0, 0)))
            backend.reply("sources/ha/status", SourceStatus("waiting-for-data"))

            // when and then
            shoot("sources", backend, { AppShell("sources", true, true, {}) { SourcesScreen() } }) {
                awaitText("Waiting for data")
                click("Living room Pico")
                awaitText("Accepted: 60 last hour, 1440 last day")
            }
            shoot("sources-list", backend, { AppShell("sources", true, true, {}) { SourcesScreen() } }) { awaitText("Waiting for data") }
            shoot("sources-edit", backend, { AppShell("sources", true, true, {}) { SourcesScreen() } }) {
                awaitText("Waiting for data")
                click("Living room Pico")
                click("Edit source")
                awaitText("Save source")
            }
            shoot("dashboard-large-text", backend, { DashboardScreen("charts", rememberNavController()) }, Polish, 2f) {
                awaitText("Rozdzielczość")
            }
            shoot("account-large-text", backend, { AppShell("account", true, true, {}) { AccountScreen() } }, Polish, 2f) {
                awaitText("Wygląd")
            }
            shoot("sources-large-text", backend, { AppShell("sources", true, true, {}) { SourcesScreen() } }, Polish, 2f) {
                awaitText("Czeka na dane")
            }
            shoot("sources-pl", backend, { AppShell("sources", true, true, {}) { SourcesScreen() } }, Polish) {
                awaitText("Czeka na dane")
                click("Living room Pico")
                awaitText("Przyjęte: 60 w ostatniej godzinie, 1440 w ostatniej dobie")
            }
            shoot("account-pl", backend, { AppShell("account", true, true, {}) { AccountScreen() } }, Polish) { awaitText("Wygląd") }
            shoot(
                "dashboard-pl",
                backend,
                { AppShell("dashboard", true, true, {}) { DashboardScreen("charts", rememberNavController()) } },
                Polish,
            ) {
                awaitText("Rozdzielczość")
            }
            shoot("datasets", backend, { AppShell("datasets", true, true, {}) { DatasetsScreen() } }) {
                awaitText("Climate")
                click("Climate")
                click("temperature, °C")
                awaitText("Unit (optional)")
            }
            shoot("account", backend, { AppShell("account", true, true, {}) { AccountScreen() } }) { awaitText("Appearance") }
            shoot("editor", backend, { AppShell("dashboard", true, true, {}) { DashboardScreen("charts", rememberNavController()) } }) {
                waitUntil(timeoutMillis = WAIT_MILLIS) {
                    onAllNodes(hasText("Edit dashboard") or hasContentDescription("Edit dashboard")).fetchSemanticsNodes().isNotEmpty()
                }
                onNode((hasText("Edit dashboard") or hasContentDescription("Edit dashboard")) and hasClickAction()).performClick()
                awaitText("Save dashboard")
            }
        }

        test("homeAssistant") {
            // given
            val entities =
                listOf("sensor.living_room_temperature", "sensor.ananas_soil_moisture", "sensor.boiler_state") +
                    List(20) { "sensor.device_$it" }
            val table =
                QueryResult(
                    "none",
                    entities.mapIndexed { i, entity ->
                        Series(
                            mapOf("entity" to entity),
                            listOf("lastSeen", "mean", "state"),
                            listOf(listOf(JsonPrimitive("2026-12-30T16:35:00Z"), JsonPrimitive(20.5 + i), JsonNull)),
                        )
                    },
                )
            val home =
                Dashboard(
                    id = "home",
                    title = "Home Assistant",
                    variables =
                        listOf(
                            Variable("entity", "dimension", dataset = "home", dimension = "entity"),
                            Variable("bucket", "bucket", options = listOf("raw", "1h", "1d"), default = "1h"),
                        ),
                    widgets =
                        listOf(
                            Widget("entities", "Entities", "table", w = 12, h = 3, query = Query("home", bucket = "none")),
                            Widget("stats", "Summary", "stat", w = 12, h = 2, query = Query("home", bucket = "none")),
                        ),
                    canEdit = true,
                )
            val backend = FakeBackend()
            backend.session.signIn("t1", ann)
            backend.reply("dashboards/home", home)
            backend.reply("datasets/home", Dataset(id = "home", measures = listOf(Measure("mean", label = "Average"))))
            backend.reply("query", table.copy(series = table.series), HttpMethod.Post)
            backend.reply(
                "datasets/home/dimensions/entity/values",
                entities.map { DimensionValue(it, "2026-12-01T00:00:00Z", "2026-12-30T16:35:00Z", 9576) },
            )

            // when and then
            shoot("home", backend, { DashboardScreen("home", rememberNavController()) }) { awaitText("Average") }
            shoot("home-menu", backend, { DashboardScreen("home", rememberNavController()) }) {
                awaitText("Average")
                click("Entity")
                awaitText("Last seen 12-30", substring = true)
            }
        }
    })
