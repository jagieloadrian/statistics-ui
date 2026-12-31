package com.anjo.statisticsui.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import com.anjo.statisticsui.DISCOVERY
import com.anjo.statisticsui.FakeBackend
import com.anjo.statisticsui.model.AuthConfig
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.ui.login.LoginScreen
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.ktor.http.HttpStatusCode

@OptIn(ExperimentalTestApi::class)
class LoginScreenTest :
    FunSpec({

        val ann = User(sub = "ann", role = "admin")

        test("providerErrorIsShownNextToTheButton") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.provider()
                backend.fail(DISCOVERY, HttpStatusCode.ServiceUnavailable, "Down")
                show(backend) { LoginScreen(onSignedIn = {}) }

                // when
                awaitText("Sign in with Authentik")
                click("Sign in with Authentik")

                // then
                awaitText("The sign-in provider answered 503 Service Unavailable, try again")
                onAllNodes(hasSetTextAction()).assertCountEquals(0)
            }
        }

        test("unreachableServerCanBeRetried") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.offline = true
                var signedIn: User? = null
                show(backend) { LoginScreen(onSignedIn = { signedIn = it }) }
                awaitText("Try again")

                // when
                backend.offline = false
                backend.reply("auth/config", AuthConfig())
                backend.reply("me", ann)
                click("Try again")
                waitUntil(timeoutMillis = WAIT_MILLIS) { signedIn != null }

                // then
                signedIn shouldBe ann
            }
        }

        test("accountWithoutARoleSeesNoAccess") {
            uiTest {
                // given
                val backend = FakeBackend()
                backend.reply("auth/config", AuthConfig())
                backend.fail("me", HttpStatusCode.Forbidden, "Your account has no Statistics role")

                // when
                show(backend) { LoginScreen(onSignedIn = {}) }

                // then
                awaitText("No access")
                awaitText("Ask an admin to add you to a Statistics group in Authentik.")
            }
        }
    })
