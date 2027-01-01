package com.codexo.notes.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.codexo.notes.ui.about.AboutScreen
import com.codexo.notes.ui.editor.EditorScreen
import com.codexo.notes.ui.notes.NotesScreen
import com.codexo.notes.ui.settings.SettingsScreen
import kotlinx.serialization.Serializable

@Serializable
private object NotesRoute

/** [noteId] is 0 for a new note. EditorViewModel reads it by this name. */
@Serializable
private data class EditorRoute(val noteId: Long)

@Serializable
private object SettingsRoute

@Serializable
private object AboutRoute

private const val DURATION = 220

@Composable
fun JottyNavHost() {
    val navController = rememberNavController()
    // Ignores taps on a screen that is already leaving, which would open or close two screens.
    fun ifResumed(action: () -> Unit) {
        if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) action()
    }

    NavHost(
        navController = navController,
        startDestination = NotesRoute,
        modifier = Modifier.background(MaterialTheme.colorScheme.background),
        enterTransition = { slideInHorizontally(tween(DURATION)) { it / 8 } + fadeIn(tween(DURATION)) },
        exitTransition = { fadeOut(tween(DURATION)) },
        popEnterTransition = { fadeIn(tween(DURATION)) },
        popExitTransition = { slideOutHorizontally(tween(DURATION)) { it / 8 } + fadeOut(tween(DURATION)) },
    ) {
        composable<NotesRoute> {
            NotesScreen(
                onOpenNote = { ifResumed { navController.navigate(EditorRoute(it)) } },
                onOpenSettings = { ifResumed { navController.navigate(SettingsRoute) } },
                onOpenAbout = { ifResumed { navController.navigate(AboutRoute) } },
            )
        }
        composable<EditorRoute> {
            EditorScreen(onClose = dropUnlessResumed { navController.popBackStack() })
        }
        composable<SettingsRoute> {
            SettingsScreen(onBack = dropUnlessResumed { navController.popBackStack() })
        }
        composable<AboutRoute> {
            AboutScreen(onBack = dropUnlessResumed { navController.popBackStack() })
        }
    }
}
