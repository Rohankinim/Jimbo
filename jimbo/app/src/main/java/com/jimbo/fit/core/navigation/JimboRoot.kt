package com.jimbo.fit.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jimbo.fit.core.design.JimboColors
import com.jimbo.fit.data.importer.PlanEditorScreen
import com.jimbo.fit.data.importer.PlanImportScreen
import com.jimbo.fit.feature.body.BodyScreen
import com.jimbo.fit.feature.home.HomeScreen
import com.jimbo.fit.feature.progress.ProgressScreen
import com.jimbo.fit.feature.workouts.WorkoutsScreen

@Composable
fun JimboRoot() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentDestination = backStack?.destination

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
            composable(Destination.Progress.route) { ProgressScreen() }
            composable(Destination.Body.route) { BodyScreen() }
        }
    }
}
