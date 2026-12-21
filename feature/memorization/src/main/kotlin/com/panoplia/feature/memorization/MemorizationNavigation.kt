package com.panoplia.feature.memorization

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.panoplia.feature.memorization.editor.VerseEditorRoute
import com.panoplia.feature.memorization.learn.LearnRoute
import com.panoplia.feature.memorization.library.LibraryRoute
import com.panoplia.feature.memorization.review.ReviewRoute

/** Rutas públicas de la feature. :app solo usa estas constantes y funciones. */
object MemorizationDestinations {
    const val LIBRARY = "memorization"
    const val REVIEW = "memorization/review"
    internal const val ARG_VERSE_ID = "verseId"
    internal const val ARG_LEARN_AFTER_SAVE = "learnAfterSave"
    internal const val EDITOR = "memorization/editor?$ARG_VERSE_ID={$ARG_VERSE_ID}&$ARG_LEARN_AFTER_SAVE={$ARG_LEARN_AFTER_SAVE}"
    internal const val LEARN = "memorization/learn/{$ARG_VERSE_ID}"
    internal const val NO_VERSE = -1L

    /** Prefijos de rutas que son sesiones a pantalla completa (sin barra inferior). */
    val fullScreenRoutePrefixes = listOf(REVIEW, "memorization/editor", "memorization/learn")
}

fun NavController.navigateToReview(navOptions: NavOptions? = null) =
    navigate(MemorizationDestinations.REVIEW, navOptions)

fun NavController.navigateToVerseEditor(
    verseId: Long? = null,
    learnAfterSave: Boolean = false,
    navOptions: NavOptions? = null,
) = navigate(
    "memorization/editor?${MemorizationDestinations.ARG_VERSE_ID}=${verseId ?: MemorizationDestinations.NO_VERSE}" +
        "&${MemorizationDestinations.ARG_LEARN_AFTER_SAVE}=$learnAfterSave",
    navOptions,
)

fun NavController.navigateToLearn(verseId: Long, navOptions: NavOptions? = null) =
    navigate("memorization/learn/$verseId", navOptions)

/** Todas las pantallas de memorización. La navegación interna se resuelve aquí. */
fun NavGraphBuilder.memorizationGraph(navController: NavController) {
    composable(MemorizationDestinations.LIBRARY) {
        LibraryRoute(
            onAddVerse = { navController.navigateToVerseEditor() },
            onEditVerse = { navController.navigateToVerseEditor(verseId = it) },
            onLearn = { navController.navigateToLearn(it) },
            onReview = { navController.navigateToReview() },
        )
    }
    composable(
        route = MemorizationDestinations.EDITOR,
        arguments = listOf(
            navArgument(MemorizationDestinations.ARG_VERSE_ID) { type = NavType.LongType; defaultValue = MemorizationDestinations.NO_VERSE },
            navArgument(MemorizationDestinations.ARG_LEARN_AFTER_SAVE) { type = NavType.BoolType; defaultValue = false },
        ),
    ) {
        VerseEditorRoute(
            onSaved = { verseId, learnNow ->
                if (learnNow) {
                    navController.navigateToLearn(
                        verseId,
                        NavOptions.Builder().setPopUpTo(MemorizationDestinations.EDITOR, inclusive = true).build(),
                    )
                } else {
                    navController.popBackStack()
                }
            },
            onDeleted = { navController.popBackStack() },
            onBack = { navController.popBackStack() },
        )
    }
    composable(
        route = MemorizationDestinations.LEARN,
        arguments = listOf(navArgument(MemorizationDestinations.ARG_VERSE_ID) { type = NavType.LongType }),
    ) {
        LearnRoute(onFinish = { navController.popBackStack() })
    }
    composable(MemorizationDestinations.REVIEW) {
        ReviewRoute(onFinish = { navController.popBackStack() })
    }
}
