package com.panoplia.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.panoplia.feature.today.TodayRoute

/** Rutas de nivel superior. :app solo conecta las pantallas que exponen las features. */
object Routes {
    const val TODAY = "today"
}

@Composable
fun PanopliaNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.TODAY, modifier = modifier) {
        composable(Routes.TODAY) {
            // Fase 1: Leer y Memorizar añadirán sus rutas; por ahora las acciones no navegan.
            TodayRoute(
                onStartSession = {},
                onOpenReading = {},
                onOpenReview = {},
            )
        }
    }
}
