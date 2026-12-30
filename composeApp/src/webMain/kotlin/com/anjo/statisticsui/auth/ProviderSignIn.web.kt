package com.anjo.statisticsui.auth

import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.navigation.keepRequestedRoute
import kotlinx.browser.sessionStorage
import kotlinx.browser.window

private const val STATE = "oidc.state"
private const val VERIFIER = "oidc.verifier"

private val redirectUri get() = window.location.origin + "/"

actual suspend fun providerSignIn(signIn: SignIn): User? {
    val start = signIn.start(redirectUri)
    keepRequestedRoute()
    sessionStorage.setItem(STATE, start.state)
    sessionStorage.setItem(VERIFIER, start.codeVerifier)
    window.location.href = start.authorizationUrl
    return null
}

@OptIn(ExperimentalWasmJsInterop::class)
actual suspend fun resumeProviderSignIn(signIn: SignIn): User? {
    val callback = parseCallback(window.location.search) ?: return null
    window.history.replaceState(null, "", window.location.pathname)
    val state = sessionStorage.getItem(STATE)
    val verifier = sessionStorage.getItem(VERIFIER)
    listOf(STATE, VERIFIER).forEach(sessionStorage::removeItem)
    callback.error?.let { error(it) }
    if (callback.code == null || state == null || callback.state != state || verifier == null) error(strings.signInExpired)
    return signIn.finish(callback.code, verifier, redirectUri)
}

actual suspend fun providerSignOut(signIn: SignIn) {
    signIn.signOut(redirectUri)?.let { window.location.href = it }
}
