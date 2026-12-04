package com.jimbo.fit.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector

/** The four primary destinations. Routes are stable strings; do not rename casually. */
enum class Destination(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Filled.Home),
    Workouts("workouts", "Workouts", Icons.AutoMirrored.Filled.List),
    Progress("progress", "Progress", Icons.Filled.Star),
    Body("body", "Body", Icons.Filled.Person),
}
