package com.anjo.statisticsui.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.anjo.statisticsui.FakeBackend
import com.anjo.statisticsui.model.AuthConfig
import com.anjo.statisticsui.model.DefinitionSummary
import com.anjo.statisticsui.model.Prefs
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.ui.account.AccountScreen
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode

@OptIn(ExperimentalTestApi::class)
class AccountScreenTest :
    FunSpec({

        val ann = User(sub = "ann", email = "ann@example.com", name = "Ann", role = "editor", teams = listOf("statistics-team-family"))

        fun FakeBackend.account() {
            session.signIn("t1", ann)
            reply("dashboards", listOf(DefinitionSummary("energy")))
            reply("auth/config", AuthConfig())
        }

        test("previewsAndSavesPreferences") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.account()
                backend.reply(
                    "me/prefs",
                    ann.copy(prefs = Prefs(theme = "dark", accent = "purple", homeDashboard = "energy")),
                    HttpMethod.Put,
                )
                show(backend) { AccountScreen() }
                awaitText("Ann · ann@example.com · editor · family")

                // when
                pick("Theme", "dark")
                pick("Units", "imperial")
                pick("Home dashboard", "energy")
                onNodeWithContentDescription("Purple").performClick()
                type("Time zone (optional)", "Europe/Warsaw")

                // then
                backend.session.draftPrefs shouldBe
                    Prefs(timeZone = "Europe/Warsaw", units = "imperial", theme = "dark", accent = "purple", homeDashboard = "energy")
                awaitText("Colour: Purple")

                // when
                click("Save preferences")

                // then
                awaitText("Preferences saved")
                backend.sent(HttpMethod.Put, "me/prefs").single().body shouldContain "\"accent\":\"purple\""
                backend.session.draftPrefs.shouldBeNull()
            }
        }

        test("showsErrorsAndSignsOut") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.account()
                backend.fail("me/prefs", HttpStatusCode.BadRequest, "Unknown time zone", HttpMethod.Put)
                show(backend) { AccountScreen() }

                // when
                click("Save preferences")

                // then
                awaitText("Unknown time zone")

                // when
                click("Sign out")
                waitUntil(timeoutMillis = 5_000) { backend.session.token == null }

                // then
                backend.session.user.shouldBeNull()
            }
        }
    })
