package com.anjo.statisticsui.auth

import com.anjo.statisticsui.DISCOVERY
import com.anjo.statisticsui.FakeBackend
import com.anjo.statisticsui.TOKEN_ENDPOINT
import com.anjo.statisticsui.model.User
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldMatch
import io.kotest.matchers.string.shouldStartWith
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.parseQueryString

private const val REDIRECT = "https://statistics.example.com/"

class SignInTest :
    FunSpec({
        val ann = User(sub = "ann", role = "admin")

        test("challengeMatchesTheRfc7636Example") {
            codeChallenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk") shouldBe "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM"
        }

        test("startBuildsTheAuthorizationUrl") {
            // given
            val backend = FakeBackend()
            backend.provider()

            // when
            val start = backend.signIn.start(REDIRECT)

            // then
            start.authorizationUrl shouldStartWith "https://auth.example.com/application/o/authorize/?"
            start.codeVerifier shouldMatch Regex("[0-9a-f]{64}")
            Url(start.authorizationUrl).parameters.entries().associate { it.key to it.value.single() } shouldBe
                mapOf(
                    "response_type" to "code",
                    "client_id" to "statistics",
                    "redirect_uri" to REDIRECT,
                    "scope" to "openid email profile",
                    "state" to start.state,
                    "code_challenge" to codeChallenge(start.codeVerifier),
                    "code_challenge_method" to "S256",
                )
            backend.signIn.start(REDIRECT).state shouldNotBe start.state
        }

        test("finishExchangesTheCodeAndLoadsTheUser") {
            // given
            val backend = FakeBackend()
            backend.provider()
            backend.reply("me", ann)

            // when
            val user = backend.signIn.finish("c1", "v1", REDIRECT)

            // then
            user shouldBe ann
            backend.session.token shouldBe "a1"
            backend.session.user shouldBe ann
            backend.sent(HttpMethod.Get, "me").single().authorization shouldBe "Bearer a1"
            val exchange = backend.sent(HttpMethod.Post, TOKEN_ENDPOINT).single()
            exchange.authorization.shouldBeNull()
            parseQueryString(exchange.body).entries().associate { it.key to it.value.single() } shouldBe
                mapOf(
                    "grant_type" to "authorization_code",
                    "client_id" to "statistics",
                    "code" to "c1",
                    "code_verifier" to "v1",
                    "redirect_uri" to REDIRECT,
                )
        }

        test("refusedCodeKeepsTheUserSignedOut") {
            // given
            val backend = FakeBackend()
            backend.provider()
            backend.json(TOKEN_ENDPOINT, """{"error":"invalid_grant"}""", HttpMethod.Post, HttpStatusCode.BadRequest)

            // when
            val error = shouldThrow<IllegalStateException> { backend.signIn.finish("used", "v1", REDIRECT) }

            // then
            error.message shouldBe "The sign-in provider answered 400 Bad Request, try again"
            backend.session.token.shouldBeNull()
        }

        test("foreignIssuerIsRefused") {
            // given
            val backend = FakeBackend()
            backend.provider()
            backend.json(
                DISCOVERY,
                """{"issuer":"https://evil.example.com/","authorization_endpoint":"https://evil.example.com/a","token_endpoint":"https://evil.example.com/t"}""",
            )

            // when and then
            shouldThrow<IllegalStateException> { backend.signIn.start(REDIRECT) }.message shouldStartWith
                "The sign-in provider answers as https://evil.example.com/"
        }

        test("signOutClearsTheSessionAndEndsItAtTheProvider") {
            // given
            val backend = FakeBackend()
            backend.provider()
            backend.session.signIn("a1", ann, "i1")

            // when
            val url = backend.signIn.signOut(REDIRECT)

            // then
            backend.session.token.shouldBeNull()
            backend.session.idToken.shouldBeNull()
            url shouldStartWith "https://auth.example.com/application/o/statistics/end-session/?"
            Url(url.orEmpty()).parameters["id_token_hint"] shouldBe "i1"
            Url(url.orEmpty()).parameters["post_logout_redirect_uri"] shouldBe REDIRECT
        }

        test("signOutWorksWhenTheProviderIsDown") {
            // given
            val backend = FakeBackend()
            backend.session.signIn("a1", ann, "i1")
            backend.offline = true

            // when
            val url = backend.signIn.signOut(null)

            // then
            url.shouldBeNull()
            backend.session.token.shouldBeNull()
        }
    })
