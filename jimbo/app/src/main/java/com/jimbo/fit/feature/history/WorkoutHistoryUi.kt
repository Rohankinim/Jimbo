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
import com.jimbo.fit.core.design.JimboColors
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

data class WorkoutHistoryDetailState(
    val session: WorkoutSession? = null,
    val muscleGroups: List<SessionMuscleGroup> = emptyList(),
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
            val session = repository.getSession(sessionId)
            val groups = repository.getSessionMuscleGroups(sessionId)
            val exercises = repository.getSessionExercises(sessionId)
            val sessions = repository.observeCompletedSessions().let { flow ->
                var result: List<WorkoutSession> = emptyList()
                flow.collect { result = it }
                result
            }
            val exercisesBySession = sessions.associate { s ->
                s.sessionId to repository.getSessionExercises(s.sessionId)
            }
            _state.update {
                WorkoutHistoryDetailState(
                    session = session,
                    muscleGroups = groups,
                    exercises = exercises,
                    prs = WorkoutAnalytics.detectSessionPRs(sessionId, sessions, exercisesBySession),
                )
            }
        }
    }
}

class WorkoutHistoryDetailViewModelFactory(
    private val application: Application,
    private val sessionId: String,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(WorkoutHistoryDetailViewModel::class.java))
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
        OutlinedButton(onClick = onStartWorkout, modifier = Modifier.fillMaxWidth()) {
            Text("Start workout")
        }
        if (entries.isEmpty()) {
            Text(
                "No completed workouts yet. Start a session and log your exercises to build history.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            entries.forEach { entry ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDetail(entry.session.sessionId) },
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "${entry.session.workoutDate.ifBlank { "Unknown date" }} - ${entry.session.sessionName.orEmpty()}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "Muscle groups: ${entry.muscleGroupNames.joinToString(", ").ifBlank { "None" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "Completed: ${entry.completedCount}   Skipped: ${entry.skippedCount}   " +
                                "Duration: ${formatDuration(entry.session.durationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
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
        factory = WorkoutHistoryDetailViewModelFactory(application, sessionId),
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
            Text("Workout not found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Column
        }

        Text(
            "${session.workoutDate.ifBlank { "Unknown date" }} - ${session.sessionName.orEmpty()}",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            "Duration: ${formatDuration(session.durationMs)}   " +
                "Completed: ${state.exercises.count { it.isCompleted && !it.isSkipped }}   " +
                "Skipped: ${state.exercises.count { it.isSkipped }}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "Muscle groups: ${state.muscleGroups.joinToString(", ") { it.muscleGroupName }.ifBlank { "None" }}",
            style = MaterialTheme.typography.bodyMedium,
        )
        if (!session.notes.isNullOrBlank()) {
            Text("Notes: ${session.notes}", style = MaterialTheme.typography.bodySmall)
        }

        val groupTotals = WorkoutAnalytics.aggregateMuscleGroups(state.exercises)
        if (groupTotals.isNotEmpty()) {
            Text("Muscle-group volume", style = MaterialTheme.typography.titleMedium)
            groupTotals.forEach { total ->
                Text(
                    "- ${total.muscleGroupName}: ${total.completedExercises} exercises, ${total.totalCompletedSets} sets" +
                        (total.maxWeightLb?.let { ", max ${formatNumber(it)} lb" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        if (state.prs.isNotEmpty()) {
            Text("Personal records", style = MaterialTheme.typography.titleMedium, color = JimboColors.Accent)
            state.prs.forEach { pr ->
                Text(
                    "- ${pr.exerciseName}: ${pr.type.label} ${formatNumber(pr.value)} lb" +
                        (if (pr.type == WorkoutAnalytics.PRType.BEST_E1RM) " (est.)" else ""),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Text("Exercise log (original snapshot)", style = MaterialTheme.typography.titleMedium)
        state.exercises.forEach { ex ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(ex.nameSnapshot, style = MaterialTheme.typography.titleSmall)
                    val status = when {
                        ex.isCompleted -> "Done"
                        ex.isSkipped -> "Skipped"
                        else -> "Incomplete"
                    }
                    val target = listOfNotNull(
                        ex.muscleGroupName,
                        "${ex.sets} sets",
                        "${ex.performanceCategory.label} (target ${ex.targetRepsMin ?: "-"}" +
                            (ex.targetRepsMax?.takeIf { it != ex.targetRepsMin }?.let { "-$it" } ?: "") + ")",
                    ).joinToString("  |  ")
                    Text(target, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Weight: ${ex.weightLb?.let { "${formatNumber(it)} lb" } ?: "-"}   " +
                            "Actual reps: ${ex.actualReps?.toString() ?: "-"}   Status: $status",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!ex.notes.isNullOrBlank()) {
                        Text("Notes: ${ex.notes}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private fun formatDuration(ms: Long?): String {
    val totalSeconds = (ms ?: 0L) / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
}

private fun formatNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
