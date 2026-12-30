package com.anjo.statisticsui.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.performMouseInput
import androidx.navigation.compose.rememberNavController
import com.anjo.statisticsui.FakeBackend
import com.anjo.statisticsui.model.ADMIN
import com.anjo.statisticsui.model.AuthConfig
import com.anjo.statisticsui.model.Dashboard
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.DefinitionSummary
import com.anjo.statisticsui.model.DimensionValue
import com.anjo.statisticsui.model.EDITOR
import com.anjo.statisticsui.model.Measure
import com.anjo.statisticsui.model.Query
import com.anjo.statisticsui.model.QueryResult
import com.anjo.statisticsui.model.Series
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.model.Variable
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.model.WidgetOptions
import com.anjo.statisticsui.navigation.NavGraph
import com.anjo.statisticsui.ui.dashboard.DashboardScreen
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
    ready: ComposeUiTest.() -> Unit,
) = listOf("phone" to PHONE, "desktop" to DESKTOP).forEach { (device, size) ->
    listOf(false, true).forEach { dark ->
        uiTest(size) {
            show(backend) { PreviewTheme(dark, content) }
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
                waitUntil(timeoutMillis = 5_000) {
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
            backend.reply("dashboards", listOf("Epidemic runs", "Home Assistant", "Temperature").map { DefinitionSummary(it, it) })

            // when and then
            shoot("shell", backend, { NavGraph(rememberNavController()) }) { awaitText("Home Assistant") }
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
