package com.jimbo.fit.data.importer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimbo.fit.domain.model.PlannedExercise
import com.jimbo.fit.domain.model.WorkoutDay

private fun String.positiveIntOrNull(): Int? =
    trim().takeIf { it.isNotEmpty() }?.toIntOrNull()?.takeIf { it > 0 }

private fun String.positiveDoubleOrNull(): Double? =
    trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()?.takeIf { it > 0.0 }

@Composable
fun PlanEditorScreen(planId: String, onBack: () -> Unit) {
    val application = LocalContext.current.applicationContext as android.app.Application
    val viewModel: PlanEditorViewModel = viewModel(
        key = planId,
        factory = PlanEditorViewModel.factory(application, planId),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Edit plan", style = MaterialTheme.typography.headlineMedium)
        OutlinedButton(onClick = onBack) { Text("Back") }

        val plan = state.plan
        if (plan == null) {
            Text(state.message ?: "Loading plan...")
            return@Column
        }

        OutlinedTextField(
            value = plan.name,
            onValueChange = { viewModel.updatePlanName(it) },
            label = { Text("Plan name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.days.forEach { day ->
                item(key = "day-${day.dayId}") {
                    DayHeader(day)
                }
                val exercises = state.exercisesByDay[day.dayId].orEmpty()
                items(exercises, key = { it.plannedExerciseId }) { exercise ->
                    ExerciseEditorRow(
                        exercise = exercise,
                        onUpdate = { transform -> viewModel.updateExercise(exercise.plannedExerciseId, transform) },
                    )
                }
            }
        }

        Button(onClick = { viewModel.save() }, modifier = Modifier.fillMaxWidth()) { Text("Save plan") }
        state.message?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun DayHeader(day: WorkoutDay) {
    Text(day.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun ExerciseEditorRow(
    exercise: PlannedExercise,
    onUpdate: ((PlannedExercise) -> PlannedExercise) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(exercise.nameSnapshot, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = if (exercise.targetSets > 0) exercise.targetSets.toString() else "",
                    onValueChange = { value -> onUpdate { it.copy(targetSets = value.positiveIntOrNull() ?: 0) } },
                    label = { Text("Sets") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.7f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = exercise.repMin?.toString().orEmpty(),
                    onValueChange = { value -> onUpdate { it.copy(repMin = value.positiveIntOrNull()) } },
                    label = { Text("Rep min") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = exercise.repMax?.toString().orEmpty(),
                    onValueChange = { value -> onUpdate { it.copy(repMax = value.positiveIntOrNull()) } },
                    label = { Text("Rep max") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = exercise.targetWeightLb?.let { trimNumber(it) }.orEmpty(),
                    onValueChange = { value -> onUpdate { it.copy(targetWeightLb = value.positiveDoubleOrNull()) } },
                    label = { Text("Target lb") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = exercise.targetDurationSeconds?.toString().orEmpty(),
                    onValueChange = { value -> onUpdate { it.copy(targetDurationSeconds = value.positiveIntOrNull()) } },
                    label = { Text("Seconds") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
            }
            OutlinedTextField(
                value = exercise.notes.orEmpty(),
                onValueChange = { value -> onUpdate { it.copy(notes = value.takeIf { it.isNotBlank() }) } },
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
    }
}

private fun trimNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
