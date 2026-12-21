package com.panoplia.app.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavOptions
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.panoplia.app.R
import com.panoplia.feature.memorization.MemorizationDestinations
import com.panoplia.feature.memorization.memorizationGraph
import com.panoplia.feature.memorization.navigateToReview
import com.panoplia.feature.memorization.navigateToVerseEditor
import com.panoplia.feature.reading.READING_ROUTE
import com.panoplia.feature.reading.readingScreen
import com.panoplia.feature.settings.ONBOARDING_ROUTE
import com.panoplia.feature.settings.SETTINGS_ROUTE
import com.panoplia.feature.settings.onboardingScreen
import com.panoplia.feature.settings.settingsScreen
import com.panoplia.feature.today.TODAY_ROUTE
import com.panoplia.feature.today.todayScreen
import kotlinx.coroutines.launch

/** Destinos de la barra inferior. */
private enum class TopLevelDestination(val route: String, @param:StringRes val label: Int, val icon: ImageVector) {
    TODAY(TODAY_ROUTE, R.string.nav_today, Icons.Filled.Home),
    READING(READING_ROUTE, R.string.nav_reading, Icons.AutoMirrored.Filled.List),
    MEMORIZATION(MemorizationDestinations.LIBRARY, R.string.nav_memorization, Icons.Filled.Star),
    SETTINGS(SETTINGS_ROUTE, R.string.nav_settings, Icons.Filled.Settings),
}

/**
 * Ensambla las pantallas de las features. Aquí solo se decide a dónde lleva cada acción;
 * ninguna feature conoce a las demás.
 */
@Composable
fun PanopliaApp(showOnboarding: Boolean) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route
    val showBottomBar = currentRoute != null &&
        currentRoute != ONBOARDING_ROUTE &&
        MemorizationDestinations.fullScreenRoutePrefixes.none { currentRoute.startsWith(it) }

    Surface(color = MaterialTheme.colorScheme.background) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar {
                        TopLevelDestination.entries.forEach { destination ->
                            val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navController.navigateToTopLevel(destination.route) },
                                icon = { Icon(destination.icon, contentDescription = null) },
                                label = { Text(stringResource(destination.label)) },
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                NavHost(
                    navController = navController,
                    startDestination = if (showOnboarding) ONBOARDING_ROUTE else TODAY_ROUTE,
                ) {
                    onboardingScreen(
                        onFinished = {
                            // Primera vez: Hoy queda debajo y se abre el editor del primer versículo,
                            // que al guardar lleva directo a su sesión de aprendizaje.
                            navController.navigate(TODAY_ROUTE, NavOptions.Builder().setPopUpTo(ONBOARDING_ROUTE, inclusive = true).build())
                            navController.navigateToVerseEditor(learnAfterSave = true)
                        },
                    )
                    todayScreen(
                        onOpenReading = { navController.navigateToTopLevel(READING_ROUTE) },
                        onOpenReview = { navController.navigateToReview() },
                        onLearnNew = { navController.navigateToTopLevel(MemorizationDestinations.LIBRARY) },
                    )
                    readingScreen()
                    memorizationGraph(navController)
                    settingsScreen(onShowMessage = { message -> scope.launch { snackbarHostState.showSnackbar(message) } })
                }
            }
        }
    }
}

private fun NavHostController.navigateToTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
