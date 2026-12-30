package com.anjo.statisticsui

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import androidx.navigation.ExperimentalBrowserHistoryApi
import androidx.navigation.bindToBrowserNavigation
import com.anjo.statisticsui.navigation.PlatformNavigation
import com.anjo.statisticsui.navigation.keepRequestedRoute
import com.anjo.statisticsui.navigation.takeRequestedRoute
import kotlinx.browser.window
import org.w3c.dom.events.Event

@OptIn(ExperimentalComposeUiApi::class, ExperimentalBrowserHistoryApi::class)
fun main() {
    keepRequestedRoute()
    val platform = PlatformNavigation(takeRequestedRoute = ::takeRequestedRoute, followHistory = { it.bindToBrowserNavigation() })
    window.addEventListener("beforeunload", { event: Event -> if (platform.leaveGuard.unsaved) event.preventDefault() })
    ComposeViewport {
        App(platform)
    }
}
