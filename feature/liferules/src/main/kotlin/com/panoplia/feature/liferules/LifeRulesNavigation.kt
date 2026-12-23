package com.panoplia.feature.liferules

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

object LifeRulesDestinations {
    const val MANAGE = "liferules/manage"
    const val CHECK_IN = "liferules/checkin"
}

fun NavGraphBuilder.lifeRulesGraph(navController: NavController) {
    composable(LifeRulesDestinations.MANAGE) { LifeRulesRoute(onBack = { navController.popBackStack() }) }
    composable(LifeRulesDestinations.CHECK_IN) {
        CheckInRoute(
            onBack = { navController.popBackStack() },
            onEditRules = { navController.navigateToLifeRules() },
        )
    }
}

fun NavController.navigateToLifeRules() = navigate(LifeRulesDestinations.MANAGE) { launchSingleTop = true }
fun NavController.navigateToCheckIn() = navigate(LifeRulesDestinations.CHECK_IN) { launchSingleTop = true }
