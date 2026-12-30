package com.anjo.statisticsui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.savedstate.read
import com.anjo.statisticsui.auth.Session
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.ui.account.AccountScreen
import com.anjo.statisticsui.ui.admin.DatasetsScreen
import com.anjo.statisticsui.ui.admin.SourcesScreen
import com.anjo.statisticsui.ui.common.LeaveDialog
import com.anjo.statisticsui.ui.common.LeaveGuard
import com.anjo.statisticsui.ui.common.LocalLeaveGuard
import com.anjo.statisticsui.ui.dashboard.DashboardScreen
import com.anjo.statisticsui.ui.home.HomeScreen
import com.anjo.statisticsui.ui.login.LoginScreen
import com.anjo.statisticsui.ui.splash.SplashScreen
import kotlinx.coroutines.flow.first
import org.koin.compose.koinInject

private const val FADE_MILLIS = 200
private val PUBLIC_ROUTES = setOf(null, Screen.Splash.route, Screen.Login.route)

@Composable
fun NavGraph(
    navController: NavHostController,
    platform: PlatformNavigation = PlatformNavigation(),
    session: Session = koinInject(),
) {
    fun reset(route: String) = navController.navigate(route) { popUpTo(navController.graph.id) { inclusive = true } }

    fun goHome(user: User) {
        reset(Screen.Main.route)
        val start = platform.takeRequestedRoute() ?: user.prefs.homeDashboard?.let(Screen.DashboardView::route)
        if (start == null || start == Screen.Main.route) return
        try {
            navController.navigate(start)
        } catch (e: IllegalArgumentException) {
            reset(Screen.Main.route)
        }
    }

    fun open(screen: Screen) =
        navController.navigate(screen.route) {
            popUpTo(Screen.Main.route)
            launchSingleTop = true
        }

    val signedOut = session.user == null
    LaunchedEffect(signedOut) {
        if (!signedOut) {
            navController.currentBackStackEntryFlow.first { it.destination.route !in PUBLIC_ROUTES }
            platform.followHistory(navController)
        } else if (navController.currentDestination?.route !in PUBLIC_ROUTES) {
            reset(Screen.Login.route)
        }
    }

    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val guard = platform.leaveGuard
    CompositionLocalProvider(LocalLeaveGuard provides guard) {
        AppShell(
            route = route,
            visible = route !in PUBLIC_ROUTES,
            isAdmin = session.isAdmin,
            onOpen = { screen -> guard.leave { open(screen) } },
        ) { Routes(navController, ::reset, ::goHome) }
        LeaveDialog(guard)
    }
}

@Composable
private fun Routes(
    navController: NavHostController,
    reset: (String) -> Unit,
    goHome: (User) -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        enterTransition = { fadeIn(tween(FADE_MILLIS)) },
        exitTransition = { fadeOut(tween(FADE_MILLIS)) },
    ) {
        composable(Screen.Splash.route) {
            SplashScreen { reset(Screen.Login.route) }
        }
        composable(Screen.Login.route) {
            LoginScreen(onSignedIn = goHome)
        }
        composable(Screen.Main.route) {
            HomeScreen(navController)
        }
        composable(Screen.Account.route) {
            AccountScreen()
        }
        composable(Screen.DashboardView.route) { entry ->
            DashboardScreen(entry.arguments?.read { getStringOrNull("id") }.orEmpty(), navController)
        }
        composable(Screen.Sources.route) {
            SourcesScreen()
        }
        composable(Screen.Datasets.route) {
            DatasetsScreen()
        }
    }
}
