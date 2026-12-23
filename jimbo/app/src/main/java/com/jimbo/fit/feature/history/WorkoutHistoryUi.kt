package com.jimbo.fit.feature.history

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jimbo.fit.app.JimboApp
import com.jimbo.fit.domain.model.SessionExercise
import com.jimbo.fit.domain.model.SessionMuscleGroup
import com.jimbo.fit.domain.model.WorkoutSession
import com.jimbo.fit.domain.usecase.WorkoutAnalytics
import com.jimbo.fit.domain.usecase.WorkoutAnalytics.PersonalRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class HistoryEntry(
    val session: WorkoutSession,
    val muscleGroupNames: List<String>,
    val completedCount: Int,
)

class WorkoutHistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as JimboApp).container.repository

    private val _entries = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val entries: StateFlow<List<HistoryEntry>> = _entries.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeCompletedSessions().collect { sessions ->
                val loaded = sessions.mapNotNull { session ->
                    val groups = repository.getSessionMuscleGroups(session.sessionId)
                        .map { it.muscleGroupName }
                    val exercises = repository.getSessionExercises(session.sessionId)
                    val completedCount = exercises.count { WorkoutAnalytics.isUsable(it) }
                    // Finalized workouts with >=1 explicitly completed exercise only.
                    if (completedCount == 0) return@mapNotNull null
                    HistoryEntry(
                        session = session,
                        muscleGroupNames = groups,
                        completedCount = completedCount,
                    )
                }
                _entries.update { loaded }
            }
        }
    }
}

data class WorkoutHistoryDetailState(
    val session: WorkoutSession? = null,
    val groups: List<SessionMuscleGroup> = emptyList(),
    val exercises: List<SessionExercise> = emptyList(),
    val prs: List<PersonalRecord> = emptyList(),
)

class WorkoutHistoryDetailViewModel(
    application: Application,
    private val sessionId: String,
) : AndroidViewModel(application) {
    private val repository = (application as JimboApp).container.repository
    private val _state = MutableStateFlow(WorkoutHistoryDetailState())
    val state: StateFlow<WorkoutHistoryDetailState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeCompletedSessions().collect { sessions ->
                val session = sessions.firstOrNull { it.sessionId == sessionId }
                val groups = repository.getSessionMuscleGroups(sessionId)
                val exercises = repository.getSessionExercises(sessionId)
                val bySession = sessions.associate { s -> s.sessionId to repository.getSessionExercises(s.sessionId) }
                val prs = WorkoutAnalytics.detectSessionPRs(sessionId, sessions, bySession)
                _state.update { WorkoutHistoryDetailState(session, groups, exercises, prs) }
            }
        }
    }
}

class WorkoutHistoryDetailVmFactory(
    private val application: Application,
    private val sessionId: String,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return WorkoutHistoryDetailViewModel(application, sessionId) as T
    }
}

@Composable
fun WorkoutHistoryScreen(
    onStartWorkout: () -> Unit,
    onOpenDetail: (String) -> Unit,
) {
    val viewModel: WorkoutHistoryViewModel = viewModel()
    val entries by viewModel.entries.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("History", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Completed workout logs. Tap one to see details.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (entries.isEmpty()) {
            Text("No completed workouts yet.", style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onStartWorkout) { Text("Start workout") }
            return@Column
        }

        entries.forEach { entry ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDetail(entry.session.sessionId) },
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val title = entry.session.sessionName?.takeIf { it.isNotBlank() }
                        ?: entry.muscleGroupNames.joinToString(" + ").ifBlank { "Workout" }
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(entry.session.workoutDate, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(entry.muscleGroupNames.joinToString(", ").ifBlank { "No muscle group" }, style = MaterialTheme.typography.bodySmall)
                    Text("${entry.completedCount} completed", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun WorkoutHistoryDetailScreen(
    sessionId: String,
    onBack: () -> Unit,
) {
    val application = androidx.compose.ui.platform.LocalContext.current.applicationContext as Application
    val viewModel: WorkoutHistoryDetailViewModel = viewModel(
        key = "history-$sessionId",
        factory = WorkoutHistoryDetailVmFactory(application, sessionId),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val session = state.session

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Workout detail", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onBack) { Text("Back") }
        }
        if (session == null) {
            Text("Workout not found.")
            return@Column
        }
        val title = session.sessionName?.takeIf { it.isNotBlank() }
            ?: state.groups.joinToString(" + ") { it.muscleGroupName }.ifBlank { "Workout" }
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(session.workoutDate, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(state.groups.joinToString(", ") { it.muscleGroupName }.ifBlank { "No muscle group" })

        val completed = state.exercises.filter(WorkoutAnalytics::isUsable)
        Text("${completed.size} completed exercises", style = MaterialTheme.typography.titleSmall)

        if (state.prs.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("PRs", style = MaterialTheme.typography.titleSmall, color = com.jimbo.fit.core.design.JimboColors.Accent)
                    state.prs.forEach { pr ->
                        val value = when (pr.type) {
                            WorkoutAnalytics.PRType.MAX_WEIGHT -> "${formatWeight(pr.value)} lb"
                            WorkoutAnalytics.PRType.BEST_E1RM -> "${formatWeight(pr.value)} lb est. 1RM"
                        }
                        Text("• ${pr.exerciseName} (${pr.category.label}): ${pr.type.label} — $value", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (session.notes?.isNotBlank() == true) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Workout note", style = MaterialTheme.typography.titleSmall)
                    Text(session.notes!!)
                }
            }
        }

        completed.forEach { exercise ->
            ExerciseHistoryCard(exercise)
        }
    }
}

@Composable
private fun ExerciseHistoryCard(exercise: SessionExercise) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(exercise.nameSnapshot, style = MaterialTheme.typography.titleSmall)
            val weight = exercise.weightLb?.let { "${formatWeight(it)} lb" } ?: "No weight"
            val reps = exercise.actualReps?.let { "$it reps" } ?: "No reps"
            Text("${exercise.sets} sets × $reps @ $weight", style = MaterialTheme.typography.bodyMedium)
            Text("Category: ${exercise.performanceCategory.label}", style = MaterialTheme.typography.bodySmall)
            exercise.muscleGroupName?.takeIf { it.isNotBlank() }?.let {
                Text("Muscle group: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            exercise.notes?.takeIf { it.isNotBlank() }?.let {
                Text("Note: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun formatWeight(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
