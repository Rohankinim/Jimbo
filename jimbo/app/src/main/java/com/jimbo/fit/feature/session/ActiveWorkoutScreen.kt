package com.jimbo.fit.feature.session

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import android.app.Application
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimbo.fit.core.design.JimboColors
import com.jimbo.fit.domain.model.Exercise
import com.jimbo.fit.domain.model.PerformanceCategory
import com.jimbo.fit.domain.model.SessionExercise
import com.jimbo.fit.domain.usecase.WorkoutAnalytics
import kotlinx.coroutines.delay

@Composable
fun ActiveWorkoutScreen(
    sessionId: String,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: ActiveWorkoutViewModel = viewModel(
        factory = ActiveWorkoutViewModelFactory(application, sessionId),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    var elapsedMs by remember { mutableStateOf(0L) }

    LaunchedEffect(state.session?.startAt) {
        val startedAt = state.session?.startAt ?: 0L
        while (true) {
            elapsedMs = if (startedAt > 0) System.currentTimeMillis() - startedAt else 0L
            delay(30_000L)
        }
    }

    LaunchedEffect(state.sessionEnded) {
        if (state.sessionEnded) onBack()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Active workout", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${state.session?.sessionName.orEmpty()} - ${state.session?.workoutDate.orEmpty()} - ${formatDuration(elapsedMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(onClick = onBack) { Text("Back") }
            }

            if (state.muscleGroups.isNotEmpty()) {
                Text(
                    "Muscle groups: ${state.muscleGroups.joinToString(", ") { it.muscleGroupName }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = state.session?.notes.orEmpty(),
                onValueChange = viewModel::updateSessionNotes,
                label = { Text("Session notes") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            if (state.error != null) {
                Text(state.error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(state.exercises, key = { _, ex -> ex.sessionExerciseId }) { index, ex ->
                    ExerciseLogCard(
                        exercise = ex,
                        previous = state.previousByKey[WorkoutAnalytics.categoryComparisonKey(ex)],
                        best = state.bestByKey[WorkoutAnalytics.categoryComparisonKey(ex)],
                        onUpdate = viewModel::updateExercise,
                        onToggleCompleted = { viewModel.toggleCompleted(ex) },
                        onToggleSkipped = { viewModel.toggleSkipped(ex) },
                        onCategory = { viewModel.setCategory(ex, it) },
                        onRemove = { viewModel.removeExercise(ex) },
                        onMoveUp = { viewModel.moveExercise(index, -1) },
                        onMoveDown = { viewModel.moveExercise(index, 1) },
                    )
                }
                item {
                    if (state.showAddExercise) {
                        AddExerciseRow(
                            catalog = state.catalog,
                            onAdd = { name, exercise -> viewModel.addExercise(name, exercise) },
                            onCancel = { viewModel.setAddExerciseVisible(false) },
                        )
                    } else {
                        OutlinedButton(
                            onClick = { viewModel.setAddExerciseVisible(true) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("+ Add exercise") }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = viewModel::finishSession,
                    modifier = Modifier.weight(1f),
                ) { Text("Finish workout") }
                OutlinedButton(onClick = { viewModel.requestDiscard(true) }) { Text("Discard") }
            }
        }

        if (state.showDiscardConfirm) {
            Card(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp)) {
                Column(
                    Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Discard this workout?", style = MaterialTheme.typography.titleMedium)
                    Text("Session logs will be cancelled and marked CANCELLED.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = viewModel::discardSession,
                            colors = ButtonDefaults.buttonColors(containerColor = JimboColors.Accent),
                        ) { Text("Discard") }
                        OutlinedButton(onClick = { viewModel.requestDiscard(false) }) { Text("Keep training") }
                    }
                }
            }
        }

        val summary = state.finishSummary
        if (state.showFinishSummary && summary != null) {
            Card(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp)) {
                Column(
                    Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Workout complete", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Completed: ${summary.completedCount}   Skipped: ${summary.skippedCount}   " +
                            "Duration: ${formatDuration(summary.durationMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (summary.prs.isNotEmpty()) {
                        Text(
                            "Personal records:",
                            style = MaterialTheme.typography.titleSmall,
                            color = JimboColors.Accent,
                        )
                        summary.prs.forEach { pr ->
                            Text(
                                "- ${pr.exerciseName} [${pr.category.label}]: ${pr.type.label} ${trimNumber(pr.value)} lb${if (pr.type == WorkoutAnalytics.PRType.BEST_E1RM) " (est.)" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOpenHistory) { Text("View history") }
                        OutlinedButton(onClick = onBack) { Text("Done") }
                    }
                }
            }
        }
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = clickable(onClick = onClick)

@Composable
private fun ExerciseLogCard(
    exercise: SessionExercise,
    previous: SessionExercise?,
    best: SessionExercise?,
    onUpdate: (SessionExercise) -> Unit,
    onToggleCompleted: () -> Unit,
    onToggleSkipped: () -> Unit,
    onCategory: (PerformanceCategory) -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    var weightText by remember(exercise.sessionExerciseId) {
        mutableStateOf(exercise.weightLb?.let(::trimNumber).orEmpty())
    }
    var repsText by remember(exercise.sessionExerciseId) {
        mutableStateOf(exercise.actualReps?.toString().orEmpty())
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(exercise.nameSnapshot, style = MaterialTheme.typography.titleMedium)
                    val context = listOfNotNull(
                        exercise.muscleGroupName,
                        previous?.let { "Prev ${formatPerformance(it)}" },
                        best?.let { "Best ${formatPerformance(it)}" },
                    ).joinToString("  |  ")
                    if (context.isNotBlank()) {
                        Text(
                            context,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text("↑", modifier = Modifier.clickableNoRipple(onMoveUp))
                Text("↓", modifier = Modifier.clickableNoRipple(onMoveDown))
                Text("×", modifier = Modifier.clickableNoRipple(onRemove))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PerformanceCategory.entries.forEach { category ->
                    FilterChip(
                        selected = exercise.performanceCategory == category,
                        onClick = { onCategory(category) },
                        label = {
                            Text(
                                when (category) {
                                    PerformanceCategory.NORMAL -> "Normal 10"
                                    PerformanceCategory.HEAVY -> "Heavy 6"
                                    PerformanceCategory.MAX_PR -> "Max PR 2-3"
                                },
                            )
                        },
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Sets", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { onUpdate(exercise.copy(sets = (exercise.sets - 1).coerceAtLeast(1))) }) {
                    Text("-")
                }
                Text(exercise.sets.toString(), style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = { onUpdate(exercise.copy(sets = (exercise.sets + 1).coerceAtMost(20))) }) {
                    Text("+")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { value ->
                        weightText = value
                        when {
                            value.isBlank() -> onUpdate(exercise.copy(weightLb = null))
                            value.toDoubleOrNull() != null -> onUpdate(exercise.copy(weightLb = value.toDouble()))
                        }
                    },
                    label = { Text("Weight (lb)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { value ->
                        repsText = value
                        when {
                            value.isBlank() -> onUpdate(exercise.copy(actualReps = null))
                            value.toIntOrNull() != null -> onUpdate(exercise.copy(actualReps = value.toInt()))
                        }
                    },
                    label = { Text("Actual reps") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
            }

            OutlinedTextField(
                value = exercise.notes.orEmpty(),
                onValueChange = { onUpdate(exercise.copy(notes = it.ifBlank { null })) },
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onToggleCompleted,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (exercise.isCompleted) JimboColors.Accent else MaterialTheme.colorScheme.surfaceVariant,
                    ),
                    modifier = Modifier.weight(1f),
                ) { Text(if (exercise.isCompleted) "Done" else "Mark done") }
                OutlinedButton(
                    onClick = onToggleSkipped,
                    modifier = Modifier.weight(1f),
                ) { Text(if (exercise.isSkipped) "Skipped" else "Skip") }
            }
        }
    }
}

@Composable
private fun AddExerciseRow(
    catalog: List<Exercise>,
    onAdd: (String, Exercise?) -> Unit,
    onCancel: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Add exercise", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Exercise name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            if (name.isNotBlank()) {
                val matches = catalog.filter { it.name.contains(name.trim(), ignoreCase = true) }.take(4)
                matches.forEach { ex ->
                    Text(
                        ex.name,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.clickableNoRipple { onAdd(ex.name, ex) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onAdd(name, null) }, modifier = Modifier.weight(1f)) { Text("Add") }
                OutlinedButton(onClick = onCancel) { Text("Cancel") }
            }
        }
    }
}

private fun formatPerformance(ex: SessionExercise): String {
    val weight = ex.weightLb?.let { "${trimNumber(it)} lb" }
    val reps = ex.actualReps?.let { "$it reps" }
    val target = ex.targetRepsMin?.let { min ->
        val max = ex.targetRepsMax
        if (max != null && max != min) "target $min-$max" else "target $min"
    }
    return listOfNotNull(weight, reps, target).joinToString(" x ").ifBlank { "no data" }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }
}

private fun trimNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
