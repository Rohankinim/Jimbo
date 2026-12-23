package com.jimbo.fit.feature.session

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimbo.fit.core.design.JimboColors
import com.jimbo.fit.domain.model.PerformanceCategory
import com.jimbo.fit.domain.model.SessionExercise
import com.jimbo.fit.domain.usecase.LoggedExerciseValues
import com.jimbo.fit.domain.usecase.WorkoutAnalytics
import java.util.Locale

@Composable
fun ActiveWorkoutScreen(
    sessionId: String,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: ActiveWorkoutViewModel = viewModel(
        key = "active-$sessionId",
        factory = ActiveWorkoutVmFactory(application, sessionId),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.sessionEnded) {
        if (state.sessionEnded && !state.showFinishSummary) onBack()
    }

    val session = state.session
    if (session == null) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Workout log", style = MaterialTheme.typography.headlineMedium)
            Text("Loading workout...")
            OutlinedButton(onClick = onBack) { Text("Back") }
        }
        return
    }

    if (state.showFinishSummary) {
        FinishSummaryScreen(
            summary = state.finishSummary,
            onOpenHistory = onOpenHistory,
            onDone = onBack,
        )
        return
    }

    val groups = state.muscleGroups.joinToString(" + ") { it.muscleGroupName }.ifBlank { "Custom workout" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Workout log", style = MaterialTheme.typography.headlineSmall)
                    Text(groups, style = MaterialTheme.typography.bodyMedium, color = JimboColors.TextSecondary)
                    Text("Tap a row to edit. Tick the box when you actually did it.", style = MaterialTheme.typography.bodySmall, color = JimboColors.TextSecondary)
                }
                OutlinedButton(onClick = onBack) { Text("Back") }
            }
        }

        item {
            OutlinedTextField(
                value = session.notes.orEmpty(),
                onValueChange = viewModel::updateSessionNotes,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Workout note (optional)") },
                minLines = 1,
            )
        }

        itemsIndexed(state.exercises, key = { _, ex -> ex.sessionExerciseId }) { index, exercise ->
            ExerciseLogRow(
                exercise = exercise,
                isEditing = state.editingExerciseId == exercise.sessionExerciseId,
                previous = state.previousByKey[WorkoutAnalytics.categoryComparisonKey(exercise)],
                onToggleCompleted = { values -> viewModel.toggleCompleted(exercise, values) },
                onToggleEdit = { viewModel.toggleEditor(exercise.sessionExerciseId) },
                onSave = { transform -> viewModel.saveExercise(exercise.sessionExerciseId, transform) },
                onCategory = { viewModel.setCategory(exercise.sessionExerciseId, it) },
                onMoveUp = { viewModel.moveExercise(index, -1) },
                onMoveDown = { viewModel.moveExercise(index, 1) },
                onRemove = { viewModel.removeExercise(exercise) },
            )
        }

        item {
            if (state.showAddExercise) {
                AddExerciseCard(
                    catalogNames = state.catalog.map { it.name },
                    onAdd = viewModel::addExercise,
                    onCancel = { viewModel.setAddExerciseVisible(false) },
                )
            } else {
                OutlinedButton(onClick = { viewModel.setAddExerciseVisible(true) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Add exercise")
                }
            }
        }

        if (state.error != null) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        state.error!!,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { viewModel.requestDiscard(true) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Discard draft") }
                Button(onClick = viewModel::finishSession, modifier = Modifier.weight(1f)) {
                    Text("Finish & Save")
                }
            }
        }

        if (state.showDiscardConfirm) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Discard this draft?", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "This removes the unfinished workout draft. Completed workout history is not affected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = JimboColors.TextSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewModel.requestDiscard(false) }) { Text("Keep draft") }
                            Button(
                                onClick = viewModel::discardSession,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            ) { Text("Discard") }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.size(24.dp)) }
    }
}

@Composable
private fun ExerciseLogRow(
    exercise: SessionExercise,
    isEditing: Boolean,
    previous: SessionExercise?,
    onToggleCompleted: (LoggedExerciseValues) -> Unit,
    onToggleEdit: () -> Unit,
    onSave: ((SessionExercise) -> SessionExercise) -> Unit,
    onCategory: (PerformanceCategory) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    // Keyed only by row identity so saving on each keystroke never resets in-progress text
    // (e.g. typing "135.5" must not lose the decimal point when "135" is persisted).
    var weightText by rememberSaveable(exercise.sessionExerciseId) {
        mutableStateOf(exercise.weightLb?.let { formatWeight(it) } ?: "")
    }
    var repsText by rememberSaveable(exercise.sessionExerciseId) {
        mutableStateOf(exercise.actualReps?.toString() ?: "")
    }
    var setsText by rememberSaveable(exercise.sessionExerciseId) {
        mutableStateOf(exercise.sets.toString())
    }
    var notesText by rememberSaveable(exercise.sessionExerciseId) {
        mutableStateOf(exercise.notes.orEmpty())
    }
    var showRemoveConfirm by remember(exercise.sessionExerciseId) { mutableStateOf(false) }

    val previousLabel = previous?.let { p ->
        val w = p.weightLb?.let { formatWeight(it) + " lb" } ?: "no weight"
        val r = p.actualReps?.let { "$it reps" } ?: "reps n/a"
        "Last: $w × $r (${p.performanceCategory.label})"
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CompletionBox(
                    checked = exercise.isCompleted,
                    onClick = {
                        onToggleCompleted(
                            LoggedExerciseValues(
                                weightText = weightText,
                                repsText = repsText,
                                setsText = setsText,
                                notesText = notesText,
                            ),
                        )
                    },
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onToggleEdit),
                ) {
                    Text(exercise.nameSnapshot, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        summaryLine(exercise),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (exercise.isCompleted) JimboColors.Accent else JimboColors.TextSecondary,
                    )
                }
                OutlinedButton(onClick = onToggleEdit) {
                    Text(if (isEditing) "Close" else "Edit")
                }
            }

            if (previousLabel != null) {
                Text(previousLabel, style = MaterialTheme.typography.bodySmall, color = JimboColors.TextSecondary)
            }

            if (isEditing) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { value ->
                            weightText = value
                            val weight = value.toDoubleOrNull()
                            if (value.isBlank() || (weight != null && weight >= 0.0)) {
                                onSave { it.copy(weightLb = weight) }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("Weight (lb)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { value ->
                            val digits = value.filter { it.isDigit() }
                            repsText = digits
                            val reps = digits.toIntOrNull()
                            if (digits.isBlank() || (reps != null && reps > 0)) {
                                onSave { it.copy(actualReps = reps) }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("Actual reps") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { value ->
                            val digits = value.filter { it.isDigit() }
                            setsText = digits
                            val sets = digits.toIntOrNull()
                            if (sets != null && sets > 0) onSave { it.copy(sets = sets) }
                        },
                        modifier = Modifier.weight(0.7f),
                        label = { Text("Sets") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }

                Text("Category (suggests reps only)", style = MaterialTheme.typography.labelMedium, color = JimboColors.TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PerformanceCategory.entries.forEach { category ->
                        FilterChip(
                            selected = exercise.performanceCategory == category,
                            onClick = { onCategory(category) },
                            label = { Text(category.label) },
                        )
                    }
                }

                OutlinedTextField(
                    value = notesText,
                    onValueChange = {
                        notesText = it
                        onSave { current -> current.copy(notes = it.ifBlank { null }) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Exercise note (optional)") },
                    minLines = 1,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onMoveUp) { Text("Up") }
                    OutlinedButton(onClick = onMoveDown) { Text("Down") }
                    OutlinedButton(
                        onClick = { showRemoveConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("Remove") }
                }
                if (showRemoveConfirm) {
                    Text("Remove this exercise from the draft?", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showRemoveConfirm = false }) { Text("Cancel") }
                        Button(
                            onClick = onRemove,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        ) { Text("Remove") }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletionBox(checked: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (checked) JimboColors.Accent else Color.Transparent, RoundedCornerShape(4.dp))
            .border(2.dp, if (checked) JimboColors.Accent else JimboColors.TextSecondary, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Completed",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun AddExerciseCard(
    catalogNames: List<String>,
    onAdd: (String, com.jimbo.fit.domain.model.Exercise?) -> Unit,
    onCancel: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Add exercise", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Exercise name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            if (name.isNotBlank()) {
                val matches = catalogNames.filter { it.contains(name, ignoreCase = true) }.take(4)
                matches.forEach { suggestion ->
                    Text(
                        suggestion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { name = suggestion }
                            .padding(vertical = 4.dp),
                        color = JimboColors.Accent,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCancel) { Text("Cancel") }
                Button(onClick = { onAdd(name, null) }) { Text("Add") }
            }
        }
    }
}

@Composable
private fun FinishSummaryScreen(
    summary: FinishSummary?,
    onOpenHistory: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Workout saved", style = MaterialTheme.typography.headlineMedium)
        if (summary == null) {
            Text("Workout saved.")
        } else {
            Text("Completed exercises: ${summary.completedCount}")
            if (summary.prs.isNotEmpty()) {
                Text("New PRs", style = MaterialTheme.typography.titleMedium, color = JimboColors.Accent)
                summary.prs.forEach { pr ->
                    val value = when (pr.type) {
                        WorkoutAnalytics.PRType.MAX_WEIGHT -> "${formatWeight(pr.value)} lb"
                        WorkoutAnalytics.PRType.BEST_E1RM -> "${formatWeight(pr.value)} lb est. 1RM"
                    }
                    Text("• ${pr.exerciseName} (${pr.category.label}): ${pr.type.label} — $value")
                }
            } else {
                Text("No new PRs this session.", color = JimboColors.TextSecondary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onOpenHistory) { Text("View history") }
            Button(onClick = onDone) { Text("Done") }
        }
    }
}

private fun summaryLine(exercise: SessionExercise): String {
    val weight = exercise.weightLb?.let { "${formatWeight(it)} lb" } ?: "weight not set"
    val reps = exercise.actualReps?.let { "$it reps" } ?: "reps not set"
    val status = if (exercise.isCompleted) "Completed" else "Not checked"
    return "${exercise.sets} sets • $weight • $reps • ${exercise.performanceCategory.label} • $status"
}

private fun formatWeight(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
