package com.jimbo.fit.feature.session

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jimbo.fit.app.JimboApp
import com.jimbo.fit.data.repository.JimboRepository
import com.jimbo.fit.domain.model.ExerciseType
import com.jimbo.fit.domain.model.PlannedExercise
import com.jimbo.fit.domain.model.SessionExercise
import com.jimbo.fit.domain.model.SessionMuscleGroup
import com.jimbo.fit.domain.model.SessionStatus
import com.jimbo.fit.domain.model.WorkoutDay
import com.jimbo.fit.domain.model.WorkoutSession
import com.jimbo.fit.domain.usecase.WorkoutPrefillResolver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class WorkoutTemplate(
    val id: String,
    val planName: String,
    val day: WorkoutDay?,
    val muscleGroupName: String,
    val exercises: List<PlannedExercise>,
    val isBlank: Boolean = false,
)

data class WorkoutSelectionUiState(
    val templates: List<WorkoutTemplate> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val error: String? = null,
    val isStarting: Boolean = false,
    val createdSessionId: String? = null,
    val existingDraft: WorkoutSession? = null,
    val showReplaceDraftConfirm: Boolean = false,
)

class WorkoutSelectionViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: JimboRepository = (application as JimboApp).container.repository

    private val _state = MutableStateFlow(WorkoutSelectionUiState())
    val state: StateFlow<WorkoutSelectionUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeActiveSession().collect { active ->
                _state.update { it.copy(existingDraft = active) }
            }
        }
        viewModelScope.launch {
            repository.observePlans().collect { plans ->
                val templates = mutableListOf<WorkoutTemplate>()
                for (plan in plans) {
                    val days = repository.getDays(plan.planId)
                    for (day in days) {
                        templates += WorkoutTemplate(
                            id = day.dayId,
                            planName = plan.name,
                            day = day,
                            muscleGroupName = day.name,
                            exercises = repository.getPlannedExercises(day.dayId),
                        )
                    }
                }
                templates += WorkoutTemplate(
                    id = BLANK_TEMPLATE_ID,
                    planName = "Custom",
                    day = null,
                    muscleGroupName = "Custom",
                    exercises = emptyList(),
                    isBlank = true,
                )
                val validIds = templates.map { it.id }.toSet()
                _state.update { current ->
                    current.copy(
                        templates = templates,
                        selectedIds = current.selectedIds.intersect(validIds),
                    )
                }
            }
        }
    }

    fun toggle(id: String) {
        _state.update { current ->
            val next = if (id in current.selectedIds) current.selectedIds - id else current.selectedIds + id
            current.copy(selectedIds = next, error = null)
        }
    }

    /** Replacing an unfinished draft requires explicit user confirmation. */
    fun startWorkout() {
        val current = _state.value
        if (current.isStarting) return
        if (current.selectedIds.isEmpty()) {
            _state.update { it.copy(error = "Select at least one muscle group to start.") }
            return
        }
        val chosen = current.templates.filter { it.id in current.selectedIds }
        if (chosen.isEmpty()) {
            _state.update { it.copy(error = "Selected muscle groups are no longer available. Refresh and try again.") }
            return
        }
        if (current.existingDraft != null && !current.showReplaceDraftConfirm) {
            _state.update { it.copy(showReplaceDraftConfirm = true, error = null) }
            return
        }
        _state.update { it.copy(isStarting = true, error = null) }
        viewModelScope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                val date = LocalDate.now().toString()
                val sessionId = UUID.randomUUID().toString()
                val session = WorkoutSession(
                    sessionId = sessionId,
                    planId = chosen.firstNotNullOfOrNull { it.day?.planId },
                    dayId = chosen.singleOrNull { it.day != null }?.day?.dayId,
                    sessionName = chosen.joinToString(" + ") { it.muscleGroupName },
                    startAt = now,
                    endAt = null,
                    status = SessionStatus.IN_PROGRESS,
                    notes = null,
                    createdAt = now,
                    updatedAt = now,
                    workoutDate = date,
                )
                val groups = chosen.mapIndexed { index, template ->
                    SessionMuscleGroup(
                        id = UUID.randomUUID().toString(),
                        sessionId = sessionId,
                        sourceDayId = template.day?.dayId,
                        muscleGroupName = template.muscleGroupName,
                        displayOrder = index,
                    )
                }
                // Latest eligible completed logs (COMPLETED sessions only; row completed & not skipped).
                val previousLogs = repository.getCompletedExerciseLogs()
                val seenExerciseIds = HashSet<String>()
                var order = 0
                val exercises = mutableListOf<SessionExercise>()
                for (template in chosen) {
                    for (planned in template.exercises.sortedBy { it.sortOrder }) {
                        val normalizedId = planned.exerciseId?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
                        if (normalizedId != null && !seenExerciseIds.add(normalizedId)) {
                            // Dedupe only when stable exerciseId matches across selected groups.
                            continue
                        }
                        val previous = WorkoutPrefillResolver.findLatestEligibleActualPerformance(
                            completedEligibleLogs = previousLogs,
                            exerciseId = planned.exerciseId,
                            nameSnapshot = planned.nameSnapshot,
                        )
                        val resolved = WorkoutPrefillResolver.resolve(previous, planned)
                        exercises += SessionExercise(
                            sessionExerciseId = UUID.randomUUID().toString(),
                            sessionId = sessionId,
                            exerciseId = planned.exerciseId,
                            nameSnapshot = planned.nameSnapshot,
                            exerciseType = if (planned.targetDurationSeconds != null || planned.targetDistanceMeters != null) {
                                ExerciseType.TIMED
                            } else {
                                ExerciseType.WEIGHTED
                            },
                            sortOrder = order++,
                            notes = planned.notes,
                            plannedExerciseId = planned.plannedExerciseId,
                            sourceDayId = template.day?.dayId,
                            muscleGroupName = template.muscleGroupName,
                            sets = resolved.sets,
                            performanceCategory = resolved.performanceCategory,
                            targetRepsMin = planned.repMin ?: resolved.reps,
                            targetRepsMax = planned.repMax ?: resolved.reps,
                            actualReps = resolved.reps,
                            weightLb = resolved.weightLb,
                            isCompleted = false,
                            isSkipped = false,
                            createdAt = now,
                            updatedAt = now,
                        )
                    }
                }
                repository.startExerciseLogSession(session, groups, exercises)
                sessionId
            }.onSuccess { sessionId ->
                _state.update { it.copy(isStarting = false, createdSessionId = sessionId) }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        isStarting = false,
                        error = "Could not start workout: ${error.message ?: "unknown error"}",
                    )
                }
            }
        }
    }

    fun cancelReplaceDraft() = _state.update { it.copy(showReplaceDraftConfirm = false) }

    fun confirmReplaceDraft() {
        _state.update { it.copy(showReplaceDraftConfirm = true) }
        startWorkout()
    }

    private companion object {
        const val BLANK_TEMPLATE_ID = "__blank__"
    }
}
