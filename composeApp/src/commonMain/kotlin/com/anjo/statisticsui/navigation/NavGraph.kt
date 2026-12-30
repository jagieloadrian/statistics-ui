package com.anjo.statisticsui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.savedstate.read
import com.anjo.statisticsui.auth.Session
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.ui.admin.DatasetsScreen
import com.anjo.statisticsui.ui.admin.SourcesScreen
import com.anjo.statisticsui.ui.dashboard.DashboardScreen
import com.anjo.statisticsui.ui.home.MainLayout
import com.anjo.statisticsui.ui.login.LoginScreen
import com.anjo.statisticsui.ui.splash.SplashScreen
import org.koin.compose.koinInject

private val PUBLIC_ROUTES = setOf(Screen.Splash.route, Screen.Login.route)

@Composable
fun NavGraph(
    navController: NavHostController,
    session: Session = koinInject(),
) {
    fun reset(route: String) = navController.navigate(route) { popUpTo(navController.graph.id) { inclusive = true } }

    fun goHome(user: User) {
        reset(Screen.Main.route)
        user.prefs.homeDashboard?.let { navController.navigate(Screen.DashboardView.route(it)) }
    }

    LaunchedEffect(session.user == null) {
        val route = navController.currentDestination?.route
        val signedOutOnProtectedScreen = session.user == null && route != null && route !in PUBLIC_ROUTES
        if (signedOutOnProtectedScreen) reset(Screen.Login.route)
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        enterTransition = { fadeIn() + slideInHorizontally() },
        exitTransition = { fadeOut() + slideOutHorizontally() },
    ) {
        composable(Screen.Splash.route) {
            SplashScreen { reset(Screen.Login.route) }
        }
        composable(Screen.Login.route) {
            LoginScreen(onSignedIn = ::goHome)
        }
        composable(Screen.Main.route) {
            MainLayout(navController = navController)
        }
        composable(Screen.DashboardView.route) { entry ->
            DashboardScreen(entry.arguments?.read { getStringOrNull("id") }.orEmpty(), navController)
        }
        composable(Screen.Sources.route) {
            SourcesScreen(navController)
        }
        composable(Screen.Datasets.route) {
            DatasetsScreen(navController)
        }
    }
}
