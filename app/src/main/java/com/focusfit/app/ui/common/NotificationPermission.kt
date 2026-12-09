package com.focusfit.app.ui.common

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/** True when FocusFit may post notifications (always true before Android 13 unless turned off in settings). */
fun Context.canPostNotifications(): Boolean = NotificationManagerCompat.from(this).areNotificationsEnabled()

/** Whether notifications are allowed, re-checked every time the screen comes back (e.g. from system settings). */
@Composable
fun rememberCanPostNotifications(): Boolean {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(context.canPostNotifications()) }
    LifecycleResumeEffect(context) {
        allowed = context.canPostNotifications()
        onPauseOrDispose { }
    }
    return allowed
}

/**
 * Returns an action that asks Android for the notification permission. Once Android no longer shows its
 * dialog (refused twice, or turned off by hand), it opens FocusFit's notification settings instead.
 */
@Composable
fun rememberAllowNotifications(): () -> Unit {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val openSettings = {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val canAskAgain = activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
        if (!granted && !canAskAgain) openSettings()
    }
    return remember(launcher) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationManagerCompat.from(context).areNotificationsEnabled() &&
                ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                openSettings()
            }
        }
    }
}
