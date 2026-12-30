package com.anjo.statisticsui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.text.intl.Locale
import androidx.navigation.compose.rememberNavController
import com.anjo.statisticsui.auth.Session
import com.anjo.statisticsui.di.StatsUIApplication
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.i18n.stringsFor
import com.anjo.statisticsui.model.Prefs
import com.anjo.statisticsui.navigation.NavGraph
import com.anjo.statisticsui.navigation.PlatformNavigation
import com.anjo.statisticsui.ui.common.LocalPrefs
import com.anjo.statisticsui.ui.theme.accentScheme
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.plugin.module.dsl.koinConfiguration

@Composable
fun App(platform: PlatformNavigation = remember { PlatformNavigation() }) {
    KoinApplication(configuration = koinConfiguration<StatsUIApplication>()) {
        val session = koinInject<Session>()
        val prefs = session.user?.prefs ?: Prefs()
        val look = session.draftPrefs ?: prefs
        val dark =
            when (look.theme) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }
        SideEffect { strings = stringsFor(look.language, Locale.current.language) }
        val colors = remember(look.accent, dark) { accentScheme(look.accent, dark) }
        MaterialTheme(colorScheme = colors) {
            CompositionLocalProvider(LocalPrefs provides prefs) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val controller = rememberNavController()
                    NavGraph(controller, platform)
                }
            }
        }
    }
}
