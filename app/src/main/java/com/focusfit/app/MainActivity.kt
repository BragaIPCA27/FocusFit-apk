package com.focusfit.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusfit.app.data.Appearance
import com.focusfit.app.data.SettingsRepository
import com.focusfit.app.data.ThemeMode
import com.focusfit.app.ui.FocusFitRoot
import com.focusfit.app.ui.theme.FocusFitTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settings: SettingsRepository

    /** Routine to open, when the app was launched from a core/mobility reminder. */
    private val pendingRoutine = mutableStateOf<String?>(null)

    /** The launch screen stays up until the theme is known, so the app never flashes the wrong colours. */
    @Volatile private var themeLoaded = false

    /** Android 9–12: apply the language picked in Profile (13+ does this itself). */
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.focusfit.app.ui.common.AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { !themeLoaded }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) pendingRoutine.value = intent.getStringExtra(EXTRA_ROUTINE_ID)
        setContent {
            val appearance: Appearance? by settings.appearance.collectAsStateWithLifecycle(initialValue = null)
            val a = appearance ?: return@setContent
            SideEffect { themeLoaded = true }
            val dark = when (a.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Status and navigation bar icons follow the app's theme, not only the system's.
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            FocusFitTheme(darkTheme = dark, dynamicColor = a.wallpaperColors) {
                FocusFitRoot(
                    pendingRoutine = pendingRoutine.value,
                    onRoutineOpened = { pendingRoutine.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_ROUTINE_ID)?.let { pendingRoutine.value = it }
    }

    companion object {
        const val EXTRA_ROUTINE_ID = "routine_id"
    }
}
