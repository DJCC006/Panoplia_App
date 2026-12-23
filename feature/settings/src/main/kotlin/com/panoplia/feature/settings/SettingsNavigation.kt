package com.panoplia.feature.settings

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

const val SETTINGS_ROUTE = "settings"
const val ONBOARDING_ROUTE = "onboarding"

fun NavGraphBuilder.settingsScreen(onShowMessage: (String) -> Unit, onOpenMonkMode: () -> Unit, onOpenLifeRules: () -> Unit) {
    composable(SETTINGS_ROUTE) { SettingsRoute(onShowMessage = onShowMessage, onOpenMonkMode = onOpenMonkMode, onOpenLifeRules = onOpenLifeRules) }
}

/** [onFinished] se llama cuando el usuario guardó plan y meta; :app decide a dónde ir. */
fun NavGraphBuilder.onboardingScreen(onFinished: () -> Unit) {
    composable(ONBOARDING_ROUTE) { OnboardingRoute(onFinished = onFinished) }
}
