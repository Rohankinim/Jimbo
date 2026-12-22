package com.jimbo.fit.feature.workouts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimbo.fit.domain.model.PlannedExercise
import com.jimbo.fit.domain.model.WorkoutDay

@Composable
fun WorkoutsScreen(
    onImportPlan: () -> Unit,
    onOpenPlan: (String) -> Unit,
    onStartWorkout: () -> Unit,
) {
    val viewModel: WorkoutsViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Workouts", style = MaterialTheme.typography.headlineMedium)
        Button(onClick = onStartWorkout, modifier = Modifier.fillMaxWidth()) { Text("Start workout") }
        OutlinedButton(onClick = onImportPlan, modifier = Modifier.fillMaxWidth()) { Text("Import workout plan") }

        if (state.isEmpty()) {
            Text(
                "No workout plan yet. Import a JSON routine or load the labelled sample fixture to try the flow.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state, key = { it.plan.planId }) { planWithContent ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(planWithContent.plan.name, style = MaterialTheme.typography.titleLarge)
                                OutlinedButton(onClick = { onOpenPlan(planWithContent.plan.planId) }) { Text("Edit") }
                            }
                            val byDay = planWithContent.exercises.groupBy { it.dayId }
                            planWithContent.days.forEach { day ->
                                Text(day.name, style = MaterialTheme.typography.titleSmall)
                                byDay[day.dayId].orEmpty().forEach { exercise ->
                                    Text("- ${formatExercise(exercise)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatExercise(ex: PlannedExercise): String {
    val parts = mutableListOf<String>()
    parts += "${ex.targetSets} sets"
    val reps = when {
        ex.repMin != null && ex.repMax != null && ex.repMin != ex.repMax -> "${ex.repMin}-${ex.repMax} reps"
        ex.repMin != null -> "${ex.repMin} reps"
        ex.repMax != null -> "${ex.repMax} reps"
        else -> null
    }
    if (reps != null) parts += reps
    ex.targetWeightLb?.let { parts += "${trimNumber(it)} lb" }
    ex.targetDurationSeconds?.let { parts += "${it / 60}m ${it % 60}s" }
    ex.targetDistanceMeters?.let { parts += "${trimNumber(it)} m" }
    return "${ex.nameSnapshot} (${parts.joinToString(", ")})"
}

private fun trimNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
