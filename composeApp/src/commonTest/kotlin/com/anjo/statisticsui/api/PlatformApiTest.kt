package com.anjo.statisticsui.api

import com.anjo.statisticsui.FakeBackend
import com.anjo.statisticsui.model.ImportResult
import com.anjo.statisticsui.model.Kind
import com.anjo.statisticsui.model.Prefs
import com.anjo.statisticsui.model.User
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.pluginOrNull
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

class PlatformApiTest :
    FunSpec({

        val ann = User(sub = "ann", email = "ann@example.com", role = "admin")

        test("serverErrorMessageAndDetailsAreShown") {
            // given
            val backend = FakeBackend()
            backend.json(
                "me/prefs",
                """{"error":"bad","message":"Invalid preferences","details":["unknown theme"]}""",
                HttpMethod.Put,
                HttpStatusCode.BadRequest,
            )

            // when
            val error = shouldThrow<ApiException> { backend.api.putPrefs(Prefs(theme = "x")) }

            // then
            error.message shouldBe "Invalid preferences\nunknown theme"
            error.status shouldBe 400
        }

        test("errorWithoutBodyShowsTheStatus") {
            // given
            val backend = FakeBackend()
            backend.json("me", "", status = HttpStatusCode.InternalServerError)

            // when
            val error = shouldThrow<ApiException> { backend.api.me() }

            // then
            error.message shouldBe "HTTP 500 Internal Server Error"
        }

        test("unauthorizedSignedRequestSignsOut") {
            // given
            val backend = FakeBackend()
            backend.session.signIn("expired", ann)
            backend.fail("me", HttpStatusCode.Unauthorized, "Session expired")

            // when
            shouldThrow<ApiException> { backend.api.me() }.status shouldBe 401

            // then
            backend.session.token.shouldBeNull()
            backend.session.user.shouldBeNull()
        }

        test("unreachableServerIsExplained") {
            // given
            val backend = FakeBackend()
            backend.offline = true

            // when
            val error = shouldThrow<ApiException> { backend.api.authConfig() }

            // then
            error.message shouldBe "Cannot reach the server. Check your connection and try again."
            error.status shouldBe 0
        }

        test("requestsCarryTheTokenOnlyWhenThereIsOne") {
            // given
            val backend = FakeBackend()
            backend.reply("me", ann)

            // when
            backend.api.me()
            backend.session.signIn("t1", ann)
            backend.api.me()

            // then
            backend.sent(HttpMethod.Get, "me").map { it.authorization } shouldBe listOf(null, "Bearer t1")
        }

        test("canEditIsReadButNeverSentBack") {
            // given
            val backend = FakeBackend()
            backend.json("dashboards/d1", """{"id":"d1","canEdit":true}""")
            backend.ok("dashboards/d1", HttpMethod.Put)

            // when
            val dashboard = backend.api.dashboard("d1")
            backend.api.putDashboard(dashboard)

            // then
            dashboard.canEdit shouldBe true
            backend.sent(HttpMethod.Put, "dashboards/d1").single().body shouldNotContain "canEdit"
        }

        test("meAndPrefsUpdateTheSessionUser") {
            // given
            val backend = FakeBackend()
            val dark = ann.copy(prefs = Prefs(theme = "dark"))
            backend.reply("me", ann)
            backend.reply("me/prefs", dark, HttpMethod.Put)

            // when
            backend.api.me()

            // then
            backend.session.user shouldBe ann

            // when
            backend.api.putPrefs(dark.prefs)

            // then
            backend.session.user shouldBe dark
        }

        test("forcedDeleteAndValueSearchSendParameters") {
            // given
            val backend = FakeBackend()
            backend.ok("datasets/weather", HttpMethod.Delete)
            backend.json("datasets/weather/dimensions/city/values", "[]")

            // when
            backend.api.delete(Kind.DATASETS, "weather", force = true)
            backend.api.dimensionValues("weather", "city", search = "Kra", limit = 5, offset = 10)

            // then
            backend.sent(HttpMethod.Delete, "datasets/weather").single().parameters["force"] shouldBe "true"
            val search = backend.sent(HttpMethod.Get, "datasets/weather/dimensions/city/values").single().parameters
            listOf(search["search"], search["limit"], search["offset"]) shouldBe listOf("Kra", "5", "10")
        }

        test("sharesAndCredentials") {
            // given
            val backend = FakeBackend()
            backend.json("dashboards/d1/shares", """{"groups":["statistics-team-a","statistics-team-b"]}""")
            backend.ok("dashboards/d1/shares", HttpMethod.Put)
            backend.json("sources/s1/credential", """{"token":"secret-token"}""", HttpMethod.Post)

            // when
            val shares = backend.api.shares("d1")
            backend.api.putShares("d1", listOf("statistics-team-c"))
            val token = backend.api.rotateCredential("s1")

            // then
            shares shouldBe listOf("statistics-team-a", "statistics-team-b")
            backend.sent(HttpMethod.Put, "dashboards/d1/shares").single().body shouldBe """{"groups":["statistics-team-c"]}"""
            token shouldBe "secret-token"
        }

        test("importReturnsRejectedBundleErrors") {
            // given
            val backend = FakeBackend()
            backend.json("import", """{"created":0,"updated":0,"errors":["bad id"]}""", HttpMethod.Post, HttpStatusCode.BadRequest)

            // when
            val result = backend.api.importBundle(buildJsonObject { put("sources", JsonPrimitive(1)) })

            // then
            result shouldBe ImportResult(0, 0, listOf("bad id"))
        }

        test("importFailureWithoutResultThrows") {
            // given
            val backend = FakeBackend()
            backend.fail("import", HttpStatusCode.BadRequest, "Not a bundle", HttpMethod.Post)

            // when and then
            shouldThrow<ApiException> { backend.api.importBundle(JsonPrimitive(1)) }.message shouldBe "Not a bundle"
        }

        test("importServerErrorThrows") {
            // given
            val backend = FakeBackend()
            backend.fail("import", HttpStatusCode.InternalServerError, "Down", HttpMethod.Post)

            // when and then
            shouldThrow<ApiException> { backend.api.importBundle(JsonPrimitive(1)) }.status shouldBe 500
        }

        test("productionClientNegotiatesJson") {
            // when
            val client = createHttpClient()

            // then
            client.pluginOrNull(ContentNegotiation).shouldNotBeNull()
            client.close()
        }
    })
