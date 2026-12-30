package com.anjo.statisticsui.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.navigation.compose.rememberNavController
import com.anjo.statisticsui.FakeBackend
import com.anjo.statisticsui.model.AuthConfig
import com.anjo.statisticsui.model.Dashboard
import com.anjo.statisticsui.model.DefinitionSummary
import com.anjo.statisticsui.model.Prefs
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.navigation.NavGraph
import com.anjo.statisticsui.navigation.PlatformNavigation
import com.anjo.statisticsui.ui.splash.SplashScreen
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.ktor.http.HttpStatusCode

@OptIn(ExperimentalTestApi::class)
class AppNavigationTest :
    FunSpec({

        val ann = User(sub = "ann", email = "ann@example.com", role = "admin")

        fun FakeBackend.home() {
            reply("auth/config", AuthConfig())
            reply("dashboards", listOf(DefinitionSummary("energy", "Energy")))
            reply("dashboards/energy", Dashboard(id = "energy", title = "Energy use"))
            reply("datasets", emptyList<DefinitionSummary>())
            reply("sources", emptyList<DefinitionSummary>())
            reply("me", ann)
        }

        test("splashFinishes") {
            uiTest {
                // given
                var finished = false

                // when
                show(FakeBackend()) { SplashScreen { finished = true } }

                // then
                awaitText("Your data in one place")
                waitUntil(timeoutMillis = 5_000) { finished }
            }
        }

        test("localUserOpensADashboard") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.home()
                show(backend) { NavGraph(rememberNavController()) }

                // when
                awaitText("Energy")
                click("Energy")

                // then
                awaitText("No widgets yet. Use Edit dashboard to add one.")
                awaitText("Energy use")
            }
        }

        test("adminOpensTheSourcesScreen") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.home()
                show(backend) { NavGraph(rememberNavController()) }

                // when
                awaitText("Energy")
                click("Sources")

                // then
                awaitText("New source")
            }
        }

        test("requestedRouteOpensAfterSignIn") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.home()

                // when
                show(backend) { NavGraph(rememberNavController(), PlatformNavigation(takeRequestedRoute = { "dashboard/energy" })) }

                // then
                awaitText("Energy use")
            }
        }

        test("unknownRequestedRouteOpensHome") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.home()

                // when
                show(backend) { NavGraph(rememberNavController(), PlatformNavigation(takeRequestedRoute = { "nothing/here" })) }

                // then
                awaitText("Dashboards")
            }
        }

        test("menuAsksBeforeDroppingUnsavedChanges") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.home()
                backend.reply("dashboards/energy", Dashboard(id = "energy", title = "Energy use", canEdit = true))
                backend.json("dashboards/energy/shares", """{"groups":[]}""")
                show(backend) { NavGraph(rememberNavController()) }
                awaitText("Energy")
                click("Energy")
                click("Edit dashboard")
                type("Title", "Power")

                // when
                click("Sources")
                awaitText("Discard unsaved changes?")
                click("Keep editing")

                // then
                awaitText("Save dashboard")

                // when
                click("Sources")
                click("Discard")

                // then
                awaitText("New source")
            }
        }

        test("homeDashboardOpensAndSignOutGoesToLogin") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.home()
                backend.reply("me", ann.copy(prefs = Prefs(homeDashboard = "energy")))
                show(backend) { NavGraph(rememberNavController()) }

                // when
                awaitText("Energy use")

                // then
                backend.session.user
                    ?.prefs
                    ?.homeDashboard shouldBe "energy"

                // when
                backend.provider()
                backend.session.signOut()

                // then
                awaitText("Sign in with Authentik")
            }
        }

        test("expiredTokenGoesToLogin") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.home()
                show(backend) { NavGraph(rememberNavController()) }
                awaitText("Energy")
                backend.provider()
                backend.session.signIn("expired", ann)
                backend.fail("dashboards/energy", HttpStatusCode.Unauthorized, "Sign in again")

                // when
                click("Energy")

                // then
                awaitText("Sign in with Authentik")
            }
        }
    })
