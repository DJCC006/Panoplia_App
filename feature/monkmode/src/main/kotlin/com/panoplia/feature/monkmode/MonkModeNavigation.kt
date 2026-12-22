package com.panoplia.feature.monkmode

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import java.time.LocalTime

object MonkModeDestinations {
    const val SETTINGS = "monkmode"
    const val CIRCUIT = "monkmode/circuit"
    private const val ARG_PACKAGE = "package"
    private const val ARG_UNTIL = "until"
    internal const val BLOCKED = "monkmode/blocked/{$ARG_PACKAGE}/{$ARG_UNTIL}"

    /** Rutas a pantalla completa (sin barra inferior). */
    val fullScreenRoutePrefixes = listOf(SETTINGS)

    internal fun blocked(packageName: String, until: LocalTime) = "monkmode/blocked/$packageName/${until.toSecondOfDay()}"
    internal val blockedArguments = listOf(
        navArgument(ARG_PACKAGE) { type = NavType.StringType },
        navArgument(ARG_UNTIL) { type = NavType.IntType },
    )
    internal fun readBlocked(arguments: android.os.Bundle?): Pair<String, LocalTime> =
        arguments?.getString(ARG_PACKAGE).orEmpty() to LocalTime.ofSecondOfDay((arguments?.getInt(ARG_UNTIL) ?: 0).toLong())
}

fun NavController.navigateToMonkModeSettings() = navigate(MonkModeDestinations.SETTINGS) { launchSingleTop = true }

/** Muestra el circuito. Si ya está abierto debajo de otra pantalla, vuelve a él. */
fun NavController.navigateToCircuit() {
    if (!popBackStack(MonkModeDestinations.CIRCUIT, inclusive = false)) navigate(MonkModeDestinations.CIRCUIT) { launchSingleTop = true }
}

fun NavController.navigateToBlocked(packageName: String, until: LocalTime) =
    navigate(MonkModeDestinations.blocked(packageName, until)) {
        popUpTo(MonkModeDestinations.BLOCKED) { inclusive = true }
    }

/** Nombre visible de un paso del circuito, que solo conoce :app. */
data class CircuitStepLabel(val title: String, val detail: String)

fun NavGraphBuilder.monkModeGraph(
    navController: NavController,
    stepLabel: (id: String) -> CircuitStepLabel,
    onOpenStep: (id: String) -> Unit,
) {
    composable(MonkModeDestinations.SETTINGS) { MonkModeSettingsRoute(onBack = { navController.popBackStack() }) }
    composable(MonkModeDestinations.CIRCUIT) {
        CircuitRoute(stepLabel = stepLabel, onOpenStep = onOpenStep, onClose = { navController.popBackStack() })
    }
    composable(MonkModeDestinations.BLOCKED, arguments = MonkModeDestinations.blockedArguments) { entry ->
        val (packageName, until) = MonkModeDestinations.readBlocked(entry.arguments)
        BlockedRoute(packageName = packageName, until = until, onOpenPanoplia = { navController.popBackStack() })
    }
}
