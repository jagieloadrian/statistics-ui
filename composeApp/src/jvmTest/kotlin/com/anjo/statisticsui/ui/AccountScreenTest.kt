package com.anjo.statisticsui.ui

import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.anjo.statisticsui.FakeBackend
import com.anjo.statisticsui.i18n.SYSTEM_LANGUAGE
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.i18n.stringsFor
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

        test("savesPreferencesRightAway") {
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
                awaitText("ann@example.com")
                awaitText("Editor")
                awaitText("family")

                // when
                pick("Theme", "Dark")

                // then
                awaitText("Saved")
                backend.sent(HttpMethod.Put, "me/prefs").single().body shouldContain "\"theme\":\"dark\""
                waitUntil(timeoutMillis = WAIT_MILLIS) { backend.session.draftPrefs == null }

                // when
                onNodeWithContentDescription("Purple").reveal().performClick()

                // then
                waitUntil(
                    timeoutMillis = WAIT_MILLIS,
                ) { backend.sent(HttpMethod.Put, "me/prefs").any { "\"accent\":\"purple\"" in it.body } }

                // when
                type("Time zone (optional)", "Europe/Warsaw")

                // then
                backend.session.draftPrefs?.timeZone shouldBe "Europe/Warsaw"
            }
        }

        test("changesTheLanguageRightAway") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.account()
                backend.reply("me/prefs", ann.copy(prefs = Prefs(language = "pl")), HttpMethod.Put)
                show(backend) {
                    val language = (backend.session.draftPrefs ?: backend.session.user?.prefs)?.language ?: SYSTEM_LANGUAGE
                    SideEffect { strings = stringsFor(language, "en") }
                    AccountScreen()
                }
                awaitText("Account")

                // when
                pick("Language", "Polski")

                // then
                awaitText("Konto")
                awaitText("Zapisano")
                backend.sent(HttpMethod.Put, "me/prefs").single().body shouldContain "\"language\":\"pl\""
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
                pick("Units", "Imperial")

                // then
                awaitText("Unknown time zone")

                // when
                click("Sign out")
                waitUntil(timeoutMillis = WAIT_MILLIS) { backend.session.token == null }

                // then
                backend.session.user.shouldBeNull()
            }
        }
    })
