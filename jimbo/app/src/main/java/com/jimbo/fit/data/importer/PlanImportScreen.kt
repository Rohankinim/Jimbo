package com.jimbo.fit.data.importer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimbo.fit.domain.model.PlannedExercise
import com.jimbo.fit.domain.model.WorkoutDay

@Composable
fun PlanImportScreen(onBack: () -> Unit) {
    val viewModel: PlanImportViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Import workout plan", style = MaterialTheme.typography.headlineMedium)
        OutlinedButton(onClick = onBack, enabled = !state.isBusy) { Text("Back") }

        OutlinedTextField(
            value = state.json,
            onValueChange = { viewModel.onJsonChange(it) },
            label = { Text("Plan JSON") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 260.dp),
            maxLines = 12,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { viewModel.loadSample() }, enabled = !state.isBusy) { Text("Load sample") }
            Button(onClick = { viewModel.preview() }, enabled = !state.isBusy) { Text("Preview") }
        }

        state.result?.let { result ->
            when (result) {
                is PlanImportResult.Invalid -> {
                    Text("Validation issues", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
                    result.issues.forEach { issue ->
                        Text(
                            "${issue.path}: ${issue.message}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                is PlanImportResult.Valid -> {
                    val preview = result.preview
                    Text(
                        "${preview.plan.name} - ${preview.days.size} days, ${preview.exercises.size} exercises",
                        style = MaterialTheme.typography.titleMedium,
                    )

                    val byDay = preview.exercises.groupBy { it.dayId }
                    preview.days.forEach { day ->
                        DayPreviewCard(day = day, exercises = byDay[day.dayId].orEmpty())
                    }

                    if (state.plans.isNotEmpty()) {
                        Text("Replace existing plan (optional)", style = MaterialTheme.typography.bodyMedium)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.plans.forEach { plan ->
                                FilterChip(
                                    selected = state.selectedPlanId == plan.planId,
                                    onClick = { viewModel.selectPlan(plan.planId) },
                                    label = { Text(plan.name) },
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.import(ImportMode.AS_NEW) }, enabled = !state.isBusy) {
                            Text("Import as new")
                        }
                        Button(
                            onClick = { viewModel.import(ImportMode.REPLACE) },
                            enabled = !state.isBusy && state.selectedPlanId != null,
                        ) {
                            Text("Replace selected")
                        }
                    }
                }
            }
        }

        state.message?.let { message ->
            val isError = message.startsWith("Import failed") || message.startsWith("Preview a valid") || message.startsWith("Select a plan")
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        if (state.importedPlanId != null) {
            OutlinedButton(onClick = onBack, enabled = !state.isBusy) { Text("Done - back to Workouts") }
        }

        Spacer(Modifier.width(1.dp))
    }
}

@Composable
private fun DayPreviewCard(day: WorkoutDay, exercises: List<PlannedExercise>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(day.name, style = MaterialTheme.typography.titleSmall)
            exercises.forEach { ex ->
                Text("- ${formatExercise(ex)}", style = MaterialTheme.typography.bodySmall)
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
    val detail = parts.joinToString(", ")
    return "${ex.nameSnapshot} ($detail)"
}

private fun trimNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
