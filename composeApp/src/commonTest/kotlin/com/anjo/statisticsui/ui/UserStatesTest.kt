package com.anjo.statisticsui.ui

import com.anjo.statisticsui.DISCOVERY
import com.anjo.statisticsui.FakeBackend
import com.anjo.statisticsui.model.AuthConfig
import com.anjo.statisticsui.model.DefinitionSummary
import com.anjo.statisticsui.model.Prefs
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.model.VIEWER
import com.anjo.statisticsui.settle
import com.anjo.statisticsui.stateScope
import com.anjo.statisticsui.ui.account.AccountState
import com.anjo.statisticsui.ui.home.HomeState
import com.anjo.statisticsui.ui.login.LoginState
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode

class UserStatesTest :
    FunSpec({

        val ann = User(sub = "ann", email = "ann@example.com", name = "Ann", role = "admin", prefs = Prefs(favourites = listOf("b")))
        val bob = User(sub = "bob", email = "bob@example.com", role = VIEWER)
        val dashboards = listOf(DefinitionSummary("a", "Alpha"), DefinitionSummary("b", "Beta"))

        test("homeListsFavouritesFirst") {
            // given
            val backend = FakeBackend()
            backend.session.signIn("t", ann)
            backend.reply("dashboards", dashboards)
            val state = HomeState(backend.api, backend.session, stateScope())

            // when
            state.load().join()

            // then
            state.loading shouldBe false
            state.sortedDashboards.map { it.id } shouldBe listOf("b", "a")
            state.canCreate shouldBe true
            state.isAdmin shouldBe true
        }

        test("homeShowsLoadErrors") {
            // given
            val backend = FakeBackend()
            backend.session.signIn("t", bob)
            backend.fail("dashboards", HttpStatusCode.InternalServerError, "Database down")
            val state = HomeState(backend.api, backend.session, stateScope())

            // when
            state.load().join()

            // then
            state.error shouldBe "Database down"
            state.loading shouldBe false
            state.canCreate shouldBe false
        }

        test("homeTogglesFavourites") {
            // given
            val backend = FakeBackend()
            backend.session.signIn("t", ann)
            backend.reply("me/prefs", ann.copy(prefs = Prefs(favourites = listOf("b", "a"))), HttpMethod.Put)
            val scope = stateScope()
            val state = HomeState(backend.api, backend.session, scope)

            // when
            state.toggleFavourite("a")
            scope.settle()

            // then
            backend.sent(HttpMethod.Put, "me/prefs").single().body shouldContain "\"favourites\":[\"b\",\"a\"]"
            state.favourites shouldBe listOf("b", "a")
        }

        test("accountSavesDraftPrefs") {
            // given
            val backend = FakeBackend()
            backend.session.signIn("t", ann)
            backend.reply("me/prefs", ann.copy(prefs = Prefs(theme = "dark")), HttpMethod.Put)
            val scope = stateScope()
            val state = AccountState(backend.api, backend.session, backend.signIn, scope)

            // when
            state.prefs = Prefs(theme = "dark")

            // then
            backend.session.draftPrefs shouldBe Prefs(theme = "dark")

            // when
            state.savePrefs()
            scope.settle()

            // then
            state.prefsInfo shouldBe "Preferences saved"
            backend.session.draftPrefs.shouldBeNull()
            state.prefs shouldBe Prefs(theme = "dark")
        }

        test("accountShowsPrefsErrorsAndDiscardsDrafts") {
            // given
            val backend = FakeBackend()
            backend.session.signIn("t", ann)
            backend.fail("me/prefs", HttpStatusCode.BadRequest, "Unknown time zone", HttpMethod.Put)
            val scope = stateScope()
            val state = AccountState(backend.api, backend.session, backend.signIn, scope)
            state.prefs = Prefs(timeZone = "Mars/Base")

            // when
            state.savePrefs()
            scope.settle()

            // then
            state.prefsError shouldBe "Unknown time zone"

            // when
            state.discardPrefs()

            // then
            state.prefs shouldBe ann.prefs
        }

        test("localProfileSignsInByItself") {
            // given
            val backend = FakeBackend()
            backend.reply("auth/config", AuthConfig())
            backend.reply("me", ann)
            val state = LoginState(backend.api, backend.signIn, stateScope())
            var signedIn: User? = null

            // when
            state.load { signedIn = it }

            // then
            signedIn shouldBe ann
            state.hasProvider shouldBe false
        }

        test("providerSignInWaitsForTheButton") {
            // given
            val backend = FakeBackend()
            backend.provider()
            val state = LoginState(backend.api, backend.signIn, stateScope())

            // when
            state.load { error("signed in") }

            // then
            state.hasProvider shouldBe true
            state.error.shouldBeNull()
            backend.sent(HttpMethod.Get, "me").shouldBeEmpty()
        }

        test("providerSignInFailureIsShown") {
            // given
            val backend = FakeBackend()
            backend.provider()
            backend.fail(DISCOVERY, HttpStatusCode.ServiceUnavailable, "Down")
            val scope = stateScope()
            val state = LoginState(backend.api, backend.signIn, scope)

            // when
            state.signIn {}
            scope.settle()

            // then
            state.error shouldBe "The sign-in provider answered 503 Service Unavailable, try again"
            state.waitsForProvider shouldBe false
        }

        test("accountWithoutARoleHasNoAccessAndCanSignOut") {
            // given
            val backend = FakeBackend()
            backend.reply("auth/config", AuthConfig())
            backend.fail("me", HttpStatusCode.Forbidden, "Your account has no Statistics role")
            val state = LoginState(backend.api, backend.signIn, stateScope())

            // when
            state.load {}

            // then
            state.noAccess shouldBe true
            state.error shouldBe "Your account has no Statistics role"

            // when
            state.signOut().join()

            // then
            state.noAccess shouldBe false
            state.error.shouldBeNull()
        }

        test("unavailableServerIsNotAMissingRole") {
            // given
            val backend = FakeBackend()
            backend.reply("auth/config", AuthConfig())
            backend.fail("me", HttpStatusCode.ServiceUnavailable, "Sign-in provider unavailable")
            val state = LoginState(backend.api, backend.signIn, stateScope())

            // when
            state.load {}

            // then
            state.noAccess shouldBe false
            state.error shouldBe "Sign-in provider unavailable"
        }

        test("accountLoadsUserDashboardsAndTheAdminLink") {
            // given
            val backend = FakeBackend()
            backend.provider()
            backend.reply("me", ann)
            backend.reply("dashboards", dashboards)
            val state = AccountState(backend.api, backend.session, backend.signIn, stateScope())

            // when
            state.load()

            // then
            state.user shouldBe ann
            state.dashboards shouldBe listOf("a", "b")
            state.adminUrl shouldBe "https://auth.example.com/if/admin/"

            // when
            backend.session.signIn("t", bob)
            state.load()

            // then
            state.adminUrl.shouldBeNull()
        }

        test("accountSignsOut") {
            // given
            val backend = FakeBackend()
            backend.session.signIn("t", ann)
            val state = AccountState(backend.api, backend.session, backend.signIn, stateScope())

            // when
            state.signOut().join()

            // then
            backend.session.token.shouldBeNull()
            backend.session.user.shouldBeNull()
        }
    })
