package com.focusfit.app.ui.common

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.res.stringResource
import com.focusfit.app.R
import kotlinx.coroutines.launch

/** The app-wide snackbar, shown above the bottom navigation bar. */
val LocalSnackbarHost = staticCompositionLocalOf { SnackbarHostState() }

/**
 * Returns a function that shows "[message] · Undo" and runs the undo action when it is tapped.
 * A newer message replaces an older one; the older one's item then stays deleted.
 */
@Composable
fun rememberUndoSnackbar(): (message: String, onUndo: () -> Unit) -> Unit {
    val host = LocalSnackbarHost.current
    val scope = rememberCoroutineScope()
    val undo = stringResource(R.string.undo)
    return remember(host, scope, undo) {
        { message, onUndo ->
            scope.launch {
                host.currentSnackbarData?.dismiss()
                val result = host.showSnackbar(message, actionLabel = undo, duration = SnackbarDuration.Short)
                if (result == SnackbarResult.ActionPerformed) onUndo()
            }
        }
    }
}
