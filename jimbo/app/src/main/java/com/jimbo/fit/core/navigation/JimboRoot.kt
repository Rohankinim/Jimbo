package com.jimbo.fit.core.navigation

import android.app.Application
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jimbo.fit.app.JimboApp
import com.jimbo.fit.core.design.JimboColors
import com.jimbo.fit.data.importer.PlanEditorScreen
import com.jimbo.fit.data.importer.PlanImportScreen
import com.jimbo.fit.feature.body.BodyScreen
import com.jimbo.fit.feature.history.WorkoutHistoryDetailScreen
import com.jimbo.fit.feature.history.WorkoutHistoryScreen
import com.jimbo.fit.feature.home.HomeScreen
import com.jimbo.fit.feature.progress.ProgressScreen
import com.jimbo.fit.feature.session.ActiveWorkoutScreen
import com.jimbo.fit.feature.session.WorkoutSelectionScreen
import com.jimbo.fit.feature.workouts.WorkoutsScreen

@Composable
fun JimboRoot() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentDestination = backStack?.destination

    val application = LocalContext.current.applicationContext as Application
    val repository = (application as JimboApp).container.repository
    var checkedInitialActiveSession by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // Resume an unfinished draft only once on launch. Drafts are not shown as history.
        repository.observeActiveSession().collect { active ->
            if (checkedInitialActiveSession) return@collect
            checkedInitialActiveSession = true
            if (active != null) {
                navController.navigate(AppRoute.activeWorkout(active.sessionId))
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = JimboColors.Surface) {
                Destination.entries.forEach { dest ->
                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = JimboColors.Accent,
                            selectedTextColor = JimboColors.Accent,
                            unselectedIconColor = JimboColors.TextSecondary,
                            unselectedTextColor = JimboColors.TextSecondary,
                            indicatorColor = JimboColors.SurfaceRaised,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Destination.Home.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(Destination.Home.route) { HomeScreen() }
            composable(Destination.Workouts.route) {
                WorkoutsScreen(
                    onImportPlan = { navController.navigate(AppRoute.PlanImport) },
                    onOpenPlan = { planId -> navController.navigate(AppRoute.planDetail(planId)) },
                    onStartWorkout = { navController.navigate(AppRoute.WorkoutSelection) },
                )
            }
            composable(AppRoute.PlanImport) {
                PlanImportScreen(onBack = { navController.popBackStack() })
            }
            composable(AppRoute.PlanDetailPattern) { entry ->
                PlanEditorScreen(
                    planId = entry.arguments?.getString("planId").orEmpty(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoute.WorkoutSelection) {
                WorkoutSelectionScreen(
                    onBack = { navController.popBackStack() },
                    onSessionStarted = { sessionId ->
                        navController.navigate(AppRoute.activeWorkout(sessionId)) {
                            popUpTo(AppRoute.WorkoutSelection) { inclusive = true }
                        }
                    },
                    onResumeDraft = { sessionId ->
                        navController.navigate(AppRoute.activeWorkout(sessionId)) {
                            popUpTo(AppRoute.WorkoutSelection) { inclusive = true }
                        }
                    },
                )
            }
            composable(AppRoute.ActiveWorkoutPattern) { entry ->
                ActiveWorkoutScreen(
                    sessionId = entry.arguments?.getString("sessionId").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onOpenHistory = {
                        navController.navigate(Destination.History.route) {
                            popUpTo(AppRoute.ActiveWorkoutPattern) { inclusive = true }
                        }
                    },
                )
            }
            composable(Destination.Progress.route) { ProgressScreen() }
            composable(Destination.Body.route) { BodyScreen() }
            composable(Destination.History.route) {
                WorkoutHistoryScreen(
                    onStartWorkout = { navController.navigate(AppRoute.WorkoutSelection) },
                    onOpenDetail = { sessionId ->
                        navController.navigate(AppRoute.workoutHistoryDetail(sessionId))
                    },
                )
            }
            composable(AppRoute.WorkoutHistoryDetailPattern) { entry ->
                WorkoutHistoryDetailScreen(
                    sessionId = entry.arguments?.getString("sessionId").orEmpty(),
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
