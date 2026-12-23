package com.panoplia.app.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavOptions
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.panoplia.app.R
import com.panoplia.feature.armor.ARMOR_ROUTE
import com.panoplia.feature.armor.armorScreen
import com.panoplia.feature.liferules.lifeRulesGraph
import com.panoplia.feature.liferules.navigateToCheckIn
import com.panoplia.feature.liferules.navigateToLifeRules
import com.panoplia.feature.memorization.MemorizationDestinations
import com.panoplia.feature.memorization.memorizationGraph
import com.panoplia.feature.memorization.navigateToReview
import com.panoplia.feature.memorization.navigateToVerseEditor
import com.panoplia.feature.memorization.review.REVIEW_STEP_ID
import com.panoplia.feature.monkmode.CircuitStepLabel
import com.panoplia.feature.monkmode.MonkModeDestinations
import com.panoplia.feature.monkmode.monkModeGraph
import com.panoplia.feature.monkmode.navigateToBlocked
import com.panoplia.feature.monkmode.navigateToCircuit
import com.panoplia.feature.monkmode.navigateToMonkModeSettings
import com.panoplia.feature.prayer.PRAYER_ROUTE
import com.panoplia.feature.progress.WEEK_ROUTE
import com.panoplia.feature.progress.weekScreen
import com.panoplia.feature.prayer.PRAYER_STEP_ID
import com.panoplia.feature.prayer.prayerScreen
import com.panoplia.feature.reading.READING_ROUTE
import com.panoplia.feature.reading.READING_STEP_ID
import com.panoplia.feature.reading.readingScreen
import com.panoplia.feature.settings.ONBOARDING_ROUTE
import com.panoplia.feature.settings.SETTINGS_ROUTE
import com.panoplia.feature.settings.onboardingScreen
import com.panoplia.feature.settings.settingsScreen
import com.panoplia.feature.today.TODAY_ROUTE
import com.panoplia.feature.today.todayScreen
import com.panoplia.platform.blocker.BlockedApp
import kotlinx.coroutines.launch

/** Destinos de la barra inferior. */
private enum class TopLevelDestination(val route: String, @param:StringRes val label: Int, val icon: ImageVector) {
    TODAY(TODAY_ROUTE, R.string.nav_today, Icons.Filled.Home),
    READING(READING_ROUTE, R.string.nav_reading, Icons.AutoMirrored.Filled.List),
    MEMORIZATION(MemorizationDestinations.LIBRARY, R.string.nav_memorization, Icons.Filled.Star),
    ARMOR(ARMOR_ROUTE, R.string.nav_armor, Icons.Filled.Person),
    SETTINGS(SETTINGS_ROUTE, R.string.nav_settings, Icons.Filled.Settings),
}

/**
 * Ensambla las pantallas de las features. Aquí solo se decide a dónde lleva cada acción;
 * ninguna feature conoce a las demás.
 */
@Composable
fun PanopliaApp(showOnboarding: Boolean, locked: Boolean, blockedApp: BlockedApp?, onBlockedAppShown: () -> Unit) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route
    val showBottomBar = currentRoute != null &&
        currentRoute != ONBOARDING_ROUTE &&
        (MemorizationDestinations.fullScreenRoutePrefixes + MonkModeDestinations.fullScreenRoutePrefixes).none { currentRoute.startsWith(it) }
    val stepLabels = mapOf(
        READING_STEP_ID to CircuitStepLabel(stringResource(R.string.circuit_reading), stringResource(R.string.circuit_reading_detail)),
        PRAYER_STEP_ID to CircuitStepLabel(stringResource(R.string.circuit_prayer), stringResource(R.string.circuit_prayer_detail)),
        REVIEW_STEP_ID to CircuitStepLabel(stringResource(R.string.circuit_review), stringResource(R.string.circuit_review_detail)),
    )

    // Al empezar el bloqueo se muestra el circuito, sin interrumpir una lectura, oración o repaso en curso.
    LaunchedEffect(locked) {
        if (locked && navController.currentDestination?.route == TODAY_ROUTE) navController.navigateToCircuit()
    }
    LaunchedEffect(blockedApp) {
        if (blockedApp != null && navController.currentDestination?.route != ONBOARDING_ROUTE) {
            when (val until = blockedApp.until) {
                // Si ya está en un paso se queda ahí: ir al circuito borraría el temporizador y lo escrito.
                null -> if (!isCircuitStep(navController.currentDestination?.route)) navController.navigateToCircuit()
                else -> navController.navigateToBlocked(blockedApp.packageName, until)
            }
        }
        if (blockedApp != null) onBlockedAppShown()
    }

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
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (locked && currentRoute != null && currentRoute != ONBOARDING_ROUTE && currentRoute != MonkModeDestinations.CIRCUIT) {
                    LockedBanner(onClick = { navController.navigateToCircuit() })
                }
                NavHost(
                    navController = navController,
                    modifier = Modifier.weight(1f),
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
                        onOpenPrayer = { navController.navigate(PRAYER_ROUTE) { launchSingleTop = true } },
                        onLearnNew = { navController.navigateToTopLevel(MemorizationDestinations.LIBRARY) },
                        onOpenArmor = { navController.navigateToTopLevel(ARMOR_ROUTE) },
                        onOpenCheckIn = { navController.navigateToCheckIn() },
                        onOpenWeek = { navController.navigate(WEEK_ROUTE) { launchSingleTop = true } },
                    )
                    weekScreen(onBack = { navController.popBackStack() })
                    lifeRulesGraph(navController)
                    armorScreen()
                    readingScreen()
                    memorizationGraph(navController)
                    settingsScreen(
                        onShowMessage = { message -> scope.launch { snackbarHostState.showSnackbar(message) } },
                        onOpenMonkMode = { navController.navigateToMonkModeSettings() },
                        onOpenLifeRules = { navController.navigateToLifeRules() },
                    )
                    prayerScreen(navController = navController, onBack = { navController.popBackStack() })
                    monkModeGraph(
                        navController = navController,
                        stepLabel = { id -> stepLabels[id] ?: CircuitStepLabel(id, "") },
                        // Se abren encima del circuito: "atrás" vuelve a él.
                        onOpenStep = { id ->
                            when (id) {
                                READING_STEP_ID -> navController.navigate(READING_ROUTE) { launchSingleTop = true }
                                PRAYER_STEP_ID -> navController.navigate(PRAYER_ROUTE) { launchSingleTop = true }
                                REVIEW_STEP_ID -> navController.navigateToReview()
                            }
                        },
                    )
                }
            }
        }
    }
}

private fun isCircuitStep(route: String?): Boolean =
    route != null && (route == READING_ROUTE || route == PRAYER_ROUTE || MemorizationDestinations.fullScreenRoutePrefixes.any { route.startsWith(it) })

@Composable
private fun LockedBanner(onClick: () -> Unit) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.tertiaryContainer, modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.locked_banner),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
    }
}

private fun NavHostController.navigateToTopLevel(route: String) {
    // Desde una pantalla que no es pestaña (Orar sobre Hoy), si el destino ya está en la pila basta
    // con volver a él: guardar y restaurar el estado volvería a poner encima la pantalla abierta (D-045).
    // Entre pestañas se guarda el estado como siempre (texto o temporizador de Leer).
    val onTab = TopLevelDestination.entries.any { it.route == currentDestination?.route }
    if (!onTab && runCatching { getBackStackEntry(route) }.isSuccess && popBackStack(route, inclusive = false)) return
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
