package com.anjo.statisticsui.navigation

import kotlinx.browser.sessionStorage
import kotlinx.browser.window

private const val REQUESTED_ROUTE = "nav.requested"

@OptIn(ExperimentalWasmJsInterop::class)
internal fun keepRequestedRoute() {
    val route =
        window.location.hash
            .removePrefix("#")
            .ifEmpty { return }
    sessionStorage.setItem(REQUESTED_ROUTE, route)
    window.history.replaceState(null, "", window.location.pathname + window.location.search)
}

internal fun takeRequestedRoute(): String? {
    val route = sessionStorage.getItem(REQUESTED_ROUTE)
    sessionStorage.removeItem(REQUESTED_ROUTE)
    return route
}
