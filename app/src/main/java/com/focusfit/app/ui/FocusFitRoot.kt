package com.focusfit.app.ui
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import com.focusfit.app.domain.tr
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.focusfit.app.ui.common.LocalSnackbarHost
import androidx.navigation.NavType
import com.focusfit.app.ui.settings.NotificationSettingsScreen
import com.focusfit.app.ui.settings.TargetsScreen
import com.focusfit.app.ui.exercises.ExercisesScreen
import androidx.navigation.navArgument
import com.focusfit.app.ui.onboarding.OnboardingScreen
import com.focusfit.app.ui.session.SessionScreen
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.focusfit.app.ui.habits.HabitsScreen
import com.focusfit.app.ui.plan.PlanScreen
import com.focusfit.app.ui.profile.ProfileScreen
import com.focusfit.app.ui.progress.ProgressScreen
import com.focusfit.app.ui.today.TodayScreen

private enum class Tab(val route: String, private val labelEn: String, private val labelPt: String, val icon: ImageVector) {
    TODAY("today", "Today", "Hoje", Icons.Outlined.CheckCircle),
    PLAN("plan", "Plan", "Plano", Icons.Outlined.FitnessCenter),
    HABITS("habits", "Habits", "Hábitos", Icons.Outlined.AutoStories),
    PROGRESS("progress", "Progress", "Progresso", Icons.Outlined.Insights),
    PROFILE("profile", "Profile", "Perfil", Icons.Outlined.Person);

    // Translated on every read, so a language change shows up without restarting the app.
    val label: String get() = tr(labelEn, labelPt)
}

private const val EDIT_PROFILE_ROUTE = "edit_profile"
private const val SESSION_ROUTE = "session/{routineId}"
private const val NOTIFICATIONS_ROUTE = "notifications"
private const val TARGETS_ROUTE = "targets"
private const val EXERCISES_ROUTE = "exercises"
private const val NEW_ROUTINE_ROUTE = "new_routine"
private const val GYM_ROUTE = "gym"
private const val SHOPPING_ROUTE = "shopping"

@Composable
fun FocusFitRoot(
    pendingRoutine: String? = null,
    onRoutineOpened: () -> Unit = {},
    pendingWeightLog: Boolean = false,
    onWeightLogOpened: () -> Unit = {},
    vm: RootViewModel = hiltViewModel(),
) {
    when (vm.onboarded.collectAsStateWithLifecycle().value) {
        null -> Unit // loading (a few ms)
        false -> Box(Modifier.fillMaxSize().systemBarsPadding()) {
            // Saving the profile flips `onboarded`, which swaps in the main app.
            OnboardingScreen(onFinished = {})
        }
        true -> MainScaffold(pendingRoutine, onRoutineOpened, pendingWeightLog, onWeightLogOpened)
    }
}

@Composable
private fun MainScaffold(pendingRoutine: String?, onRoutineOpened: () -> Unit, pendingWeightLog: Boolean, onWeightLogOpened: () -> Unit) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination
    val fullScreen = current?.route in setOf(EDIT_PROFILE_ROUTE, SESSION_ROUTE, NOTIFICATIONS_ROUTE, TARGETS_ROUTE, EXERCISES_ROUTE, NEW_ROUTINE_ROUTE, GYM_ROUTE, SHOPPING_ROUTE)
    val startRoutine: (String) -> Unit = { id -> nav.navigate("session/$id") }

    // Opened from a core/mobility reminder → go straight to the guided session.
    LaunchedEffect(pendingRoutine) {
        if (pendingRoutine != null) {
            startRoutine(pendingRoutine)
            onRoutineOpened()
        }
    }

    // Opened from the "Log weight" shortcut → Progress, with the weigh-in dialog open.
    LaunchedEffect(pendingWeightLog) {
        if (pendingWeightLog) {
            nav.navigate(Tab.PROGRESS.route) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
            }
        }
    }

    val snackbarHost = remember { SnackbarHostState() }
    CompositionLocalProvider(LocalSnackbarHost provides snackbarHost) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        bottomBar = {
            if (!fullScreen) NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = current?.hierarchy?.any { it.route == tab.route } == true,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                        // FocusFit green for the selected tab (the default used the orange accent).
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            nav,
            startDestination = Tab.TODAY.route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(Tab.TODAY.route) { TodayScreen(onStartRoutine = startRoutine) }
            composable(Tab.PLAN.route) {
                PlanScreen(
                    onStartRoutine = startRoutine,
                    onExercises = { nav.navigate(EXERCISES_ROUTE) },
                    onNewRoutine = { nav.navigate(NEW_ROUTINE_ROUTE) },
                    onGym = { nav.navigate(GYM_ROUTE) },
                    onShopping = { nav.navigate(SHOPPING_ROUTE) },
                )
            }
            composable(NEW_ROUTINE_ROUTE) { com.focusfit.app.ui.plan.RoutineBuilderScreen(onClose = { nav.popBackStack() }) }
            composable(GYM_ROUTE) { com.focusfit.app.ui.plan.GymScreen(onClose = { nav.popBackStack() }) }
            composable(SHOPPING_ROUTE) { com.focusfit.app.ui.plan.ShoppingListScreen(onClose = { nav.popBackStack() }) }
            composable(EXERCISES_ROUTE) { ExercisesScreen(onClose = { nav.popBackStack() }) }
            composable(SESSION_ROUTE, arguments = listOf(navArgument("routineId") { type = NavType.StringType })) {
                SessionScreen(onClose = { nav.popBackStack() })
            }
            composable(Tab.HABITS.route) { HabitsScreen() }
            composable(Tab.PROGRESS.route) { ProgressScreen(openWeightLog = pendingWeightLog, onWeightLogOpened = onWeightLogOpened) }
            composable(Tab.PROFILE.route) {
                ProfileScreen(
                    onEdit = { nav.navigate(EDIT_PROFILE_ROUTE) },
                    onNotifications = { nav.navigate(NOTIFICATIONS_ROUTE) },
                    onTargets = { nav.navigate(TARGETS_ROUTE) },
                )
            }
            composable(NOTIFICATIONS_ROUTE) { NotificationSettingsScreen(onClose = { nav.popBackStack() }) }
            composable(TARGETS_ROUTE) { TargetsScreen(onClose = { nav.popBackStack() }) }
            composable(EDIT_PROFILE_ROUTE) { OnboardingScreen(onFinished = { nav.popBackStack() }) }
        }
    }
    }
}
