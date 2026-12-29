package com.anjo.statisticsui.auth

import com.anjo.statisticsui.api.PlatformApi
import com.anjo.statisticsui.api.runSuspendCatching
import com.anjo.statisticsui.model.OidcInfo
import com.anjo.statisticsui.model.OidcProvider
import com.anjo.statisticsui.model.TokenAnswer
import com.anjo.statisticsui.model.User
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.http.URLBuilder
import io.ktor.http.isSuccess
import io.ktor.http.parameters
import io.ktor.util.generateNonceSuspend
import io.ktor.util.sha256
import org.koin.core.annotation.Singleton
import kotlin.io.encoding.Base64

private const val DISCOVERY_PATH = "/.well-known/openid-configuration"
private const val VERIFIER_LENGTH = 64

data class SignInStart(
    val authorizationUrl: String,
    val state: String,
    val codeVerifier: String,
)

@Singleton
class SignIn(
    private val client: HttpClient,
    private val api: PlatformApi,
    private val session: Session,
) {
    suspend fun start(redirectUri: String): SignInStart {
        val oidc = oidc()
        val verifier = generateNonceSuspend(VERIFIER_LENGTH)
        val state = generateNonceSuspend()
        val url =
            urlWith(
                provider(oidc).authorizationEndpoint,
                "response_type" to "code",
                "client_id" to oidc.clientId,
                "redirect_uri" to redirectUri,
                "scope" to oidc.scope,
                "state" to state,
                "code_challenge" to codeChallenge(verifier),
                "code_challenge_method" to "S256",
            )
        return SignInStart(url, state, verifier)
    }

    suspend fun finish(
        code: String,
        codeVerifier: String,
        redirectUri: String,
    ): User {
        val oidc = oidc()
        val provider = provider(oidc)
        val form =
            parameters {
                append("grant_type", "authorization_code")
                append("client_id", oidc.clientId)
                append("code", code)
                append("code_verifier", codeVerifier)
                append("redirect_uri", redirectUri)
            }
        val tokens = answer { client.submitForm(provider.tokenEndpoint, form) }.body<TokenAnswer>()
        session.signIn(tokens.accessToken, idToken = tokens.idToken)
        return api.me()
    }

    suspend fun signOut(redirectUri: String?): String? {
        val providerUrl = session.idToken?.let { runSuspendCatching { endSessionUrl(it, redirectUri) }.getOrNull() }
        session.signOut()
        return providerUrl
    }

    private suspend fun endSessionUrl(
        idToken: String,
        redirectUri: String?,
    ): String? =
        provider(oidc()).endSessionEndpoint?.let {
            urlWith(it, "id_token_hint" to idToken, "post_logout_redirect_uri" to redirectUri)
        }

    private suspend fun oidc(): OidcInfo = api.authConfig().oidc ?: error("The server has no sign-in provider")

    private suspend fun provider(oidc: OidcInfo): OidcProvider {
        val provider = answer { client.get(oidc.issuer.trimEnd('/') + DISCOVERY_PATH) }.body<OidcProvider>()
        check(provider.issuer == oidc.issuer) { "The sign-in provider answers as ${provider.issuer}, not ${oidc.issuer}" }
        return provider
    }

    private suspend fun answer(request: suspend () -> HttpResponse): HttpResponse {
        val response =
            runSuspendCatching { request() }
                .getOrElse { error("Cannot reach the sign-in provider. Check your connection and try again.") }
        if (!response.status.isSuccess()) error("The sign-in provider answered ${response.status}, try again")
        return response
    }
}

internal fun codeChallenge(verifier: String): String =
    Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(sha256(verifier.encodeToByteArray()))

private fun urlWith(
    url: String,
    vararg query: Pair<String, String?>,
): String =
    URLBuilder(url)
        .apply { query.forEach { (name, value) -> value?.let { parameters.append(name, it) } } }
        .buildString()
