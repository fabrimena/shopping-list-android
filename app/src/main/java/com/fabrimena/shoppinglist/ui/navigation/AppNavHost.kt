package com.fabrimena.shoppinglist.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fabrimena.shoppinglist.data.local.NoteType
import com.fabrimena.shoppinglist.ui.home.HomeRoute
import com.fabrimena.shoppinglist.ui.list.ShoppingListRoute
import com.fabrimena.shoppinglist.ui.note.NoteEditorRoute

private object Routes {
    const val ARG_ID = "id"
    const val HOME = "home"
    const val NOTE = "note/{$ARG_ID}"
    const val LIST = "list/{$ARG_ID}"

    fun note(id: Long) = "note/$id"
    fun list(id: Long) = "list/$id"
}

// Transiciones cortas: la navegación debe sentirse inmediata.
private const val ENTER_MS = 220
private const val EXIT_MS = 160

@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = { fadeIn(tween(ENTER_MS)) + slideInHorizontally(tween(ENTER_MS)) { it / 12 } },
        exitTransition = { fadeOut(tween(EXIT_MS)) },
        popEnterTransition = { fadeIn(tween(ENTER_MS)) },
        popExitTransition = { fadeOut(tween(EXIT_MS)) + slideOutHorizontally(tween(EXIT_MS)) { it / 12 } },
    ) {
        composable(Routes.HOME) { entry ->
            HomeRoute(
                onOpenNote = { id, type ->
                    if (entry.isResumed()) navController.navigate(routeFor(id, type))
                },
            )
        }

        composable(
            route = Routes.NOTE,
            arguments = listOf(navArgument(Routes.ARG_ID) { type = NavType.LongType }),
        ) { entry ->
            NoteEditorRoute(
                noteId = entry.noteId(),
                onBack = { navController.popIfResumed(entry) },
            )
        }

        composable(
            route = Routes.LIST,
            arguments = listOf(navArgument(Routes.ARG_ID) { type = NavType.LongType }),
        ) { entry ->
            ShoppingListRoute(
                noteId = entry.noteId(),
                onBack = { navController.popIfResumed(entry) },
            )
        }
    }
}

private fun routeFor(id: Long, type: NoteType): String = when (type) {
    NoteType.TEXT -> Routes.note(id)
    NoteType.CHECKLIST -> Routes.list(id)
}

private fun NavBackStackEntry.noteId(): Long = arguments?.getLong(Routes.ARG_ID) ?: 0L

private fun NavBackStackEntry.isResumed(): Boolean = lifecycle.currentState == Lifecycle.State.RESUMED

// Evita dobles toques: solo se navega desde la pantalla que está activa.
private fun NavHostController.popIfResumed(entry: NavBackStackEntry): Boolean {
    if (!entry.isResumed()) return false
    return popBackStack()
}
