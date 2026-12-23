package com.jimbo.fit.feature.session

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jimbo.fit.app.JimboApp
import com.jimbo.fit.data.repository.JimboRepository
import com.jimbo.fit.domain.model.Exercise
import com.jimbo.fit.domain.model.ExerciseType
import com.jimbo.fit.domain.model.PerformanceCategory
import com.jimbo.fit.domain.model.SessionExercise
import com.jimbo.fit.domain.model.SessionMuscleGroup
import com.jimbo.fit.domain.model.WorkoutSession
import com.jimbo.fit.domain.usecase.CheckboxValidation
import com.jimbo.fit.domain.usecase.LoggedExerciseValues
import com.jimbo.fit.domain.usecase.WorkoutAnalytics
import com.jimbo.fit.domain.usecase.WorkoutAnalytics.PersonalRecord
import com.jimbo.fit.domain.usecase.WorkoutCheckboxValidator
import com.jimbo.fit.domain.usecase.WorkoutDraftPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

data class FinishSummary(
    val completedCount: Int,
    val prs: List<PersonalRecord>,
)

data class ActiveWorkoutUiState(
    val session: WorkoutSession? = null,
    val muscleGroups: List<SessionMuscleGroup> = emptyList(),
    val exercises: List<SessionExercise> = emptyList(),
    val previousByKey: Map<String, SessionExercise> = emptyMap(),
    val bestByKey: Map<String, SessionExercise> = emptyMap(),
    val catalog: List<Exercise> = emptyList(),
    val editingExerciseId: String? = null,
    val showFinishSummary: Boolean = false,
    val finishSummary: FinishSummary? = null,
    val showDiscardConfirm: Boolean = false,
    val showAddExercise: Boolean = false,
    val error: String? = null,
    val sessionEnded: Boolean = false,
)

class ActiveWorkoutViewModel(
    application: Application,
    private val sessionId: String,
) : AndroidViewModel(application) {
    private val repository: JimboRepository = (application as JimboApp).container.repository
    private val writeMutex = Mutex()

    private val _state = MutableStateFlow(ActiveWorkoutUiState())
    val state: StateFlow<ActiveWorkoutUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.observeSessionMuscleGroups(sessionId),
                repository.observeSessionExercises(sessionId),
            ) { groups, exercises -> groups to exercises }.collect { (groups, exercises) ->
                _state.update { it.copy(muscleGroups = groups, exercises = exercises) }
            }
        }
        viewModelScope.launch {
            repository.observeSessions().collect { sessions ->
                _state.update { it.copy(session = sessions.firstOrNull { s -> s.sessionId == sessionId }) }
            }
        }
        viewModelScope.launch {
            runCatching {
                val completed = repository.observeCompletedSessions().first()
                val history = completed.associate { session ->
                    session.sessionId to repository.getSessionExercises(session.sessionId)
                }
                val chronological = completed.sortedBy { it.startAt }
                val previous = HashMap<String, SessionExercise>()
                val best = HashMap<String, SessionExercise>()
                for (session in chronological) {
                    for (ex in history[session.sessionId].orEmpty().filter(WorkoutAnalytics::isUsable)) {
                        val key = WorkoutAnalytics.categoryComparisonKey(ex)
                        previous[key] = ex
                        val currentBest = best[key]
                        if (currentBest == null ||
                            (ex.weightLb ?: 0.0) > (currentBest.weightLb ?: 0.0) ||
                            (WorkoutAnalytics.estimated1RmLb(ex.weightLb, ex.actualReps) ?: 0.0) >
                            (WorkoutAnalytics.estimated1RmLb(currentBest.weightLb, currentBest.actualReps) ?: 0.0)
                        ) {
                            best[key] = ex
                        }
                    }
                }
                val catalog = repository.observeExercises().first()
                _state.update { it.copy(previousByKey = previous, bestByKey = best, catalog = catalog) }
            }.onFailure { error ->
                _state.update { it.copy(error = "Could not load history: ${error.message}") }
            }
        }
    }

    fun toggleEditor(exerciseId: String) {
        _state.update { it.copy(editingExerciseId = if (it.editingExerciseId == exerciseId) null else exerciseId, error = null) }
    }

    /** Persists an edit against the latest stored row so rapid keystrokes never clobber each other. */
    fun saveExercise(exerciseId: String, transform: (SessionExercise) -> SessionExercise) {
        persistExerciseUpdate(exerciseId) { current ->
            transform(current).copy(
                // Skipped is not part of the simplified checkbox flow.
                isSkipped = false,
            )
        }
    }

    /**
     * Checkbox = completion. Ticking reads the displayed values, validates required fields,
     * saves them as actual performance, and marks completed immediately. Unticking keeps the
     * values but marks the row not completed (draft only). No auto-skip or auto-PR promotion.
     */
    fun toggleCompleted(exercise: SessionExercise, values: LoggedExerciseValues) {
        val isTicking = !exercise.isCompleted
        val validation = if (isTicking) {
            WorkoutCheckboxValidator.validate(values, exercise.nameSnapshot)
        } else {
            null
        }
        if (validation is CheckboxValidation.Invalid) {
            _state.update { it.copy(error = validation.message) }
            return
        }
        val valid = validation as? CheckboxValidation.Valid

        persistExerciseUpdate(exercise.sessionExerciseId) { current ->
            current.copy(
                weightLb = valid?.weightLb ?: current.weightLb,
                actualReps = valid?.reps ?: current.actualReps,
                sets = valid?.sets ?: current.sets,
                notes = values.notesText.trim().ifBlank { null },
                isCompleted = isTicking,
                isSkipped = false,
            )
        }
    }

    fun setCategory(exerciseId: String, category: PerformanceCategory) {
        // Category changes suggested target reps only; do not clobber actual reps/weight.
        saveExercise(exerciseId) { current ->
            current.copy(
                performanceCategory = category,
                targetRepsMin = category.targetRepsMin,
                targetRepsMax = category.targetRepsMax,
            )
        }
    }

    fun updateSessionNotes(notes: String) {
        viewModelScope.launch {
            writeMutex.withLock {
                runCatching {
                    val session = repository.observeSessions().first()
                        .firstOrNull { it.sessionId == sessionId } ?: return@withLock
                    repository.updateSession(
                        session.copy(notes = notes.ifBlank { null }, updatedAt = System.currentTimeMillis()),
                    )
                }.onFailure { error -> _state.update { it.copy(error = "Save failed: ${error.message}") } }
            }
        }
    }

    fun setAddExerciseVisible(visible: Boolean) = _state.update { it.copy(showAddExercise = visible) }

    fun addExercise(name: String, fromCatalog: Exercise? = null) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            _state.update { it.copy(error = "Enter an exercise name.") }
            return
        }
        val now = System.currentTimeMillis()
        val nextOrder = (_state.value.exercises.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val groupName = _state.value.muscleGroups.firstOrNull()?.muscleGroupName
        val exercise = SessionExercise(
            sessionExerciseId = UUID.randomUUID().toString(),
            sessionId = sessionId,
            exerciseId = fromCatalog?.exerciseId,
            nameSnapshot = fromCatalog?.name ?: trimmed,
            exerciseType = fromCatalog?.exerciseType ?: ExerciseType.WEIGHTED,
            sortOrder = nextOrder,
            notes = null,
            muscleGroupName = groupName,
            sets = 3,
            performanceCategory = PerformanceCategory.NORMAL,
            targetRepsMin = PerformanceCategory.NORMAL.targetRepsMin,
            targetRepsMax = PerformanceCategory.NORMAL.targetRepsMax,
            actualReps = PerformanceCategory.NORMAL.targetRepsMax,
            isCompleted = false,
            isSkipped = false,
            createdAt = now,
            updatedAt = now,
        )
        viewModelScope.launch {
            writeMutex.withLock {
                runCatching {
                    repository.saveSessionExercise(exercise)
                    _state.update { it.copy(showAddExercise = false, error = null, editingExerciseId = exercise.sessionExerciseId) }
                }.onFailure { error -> _state.update { it.copy(error = "Could not add exercise: ${error.message}") } }
            }
        }
    }

    fun removeExercise(exercise: SessionExercise) {
        viewModelScope.launch {
            writeMutex.withLock {
                runCatching { repository.deleteSessionExercise(exercise) }
                    .onFailure { error -> _state.update { it.copy(error = "Could not remove exercise: ${error.message}") } }
            }
        }
    }

    fun moveExercise(index: Int, delta: Int) {
        val exercises = _state.value.exercises
        val target = index + delta
        if (target !in exercises.indices) return
        val a = exercises[index]
        val b = exercises[target]
        viewModelScope.launch {
            writeMutex.withLock {
                runCatching {
                    repository.updateSessionExercise(a.copy(sortOrder = b.sortOrder, updatedAt = System.currentTimeMillis()))
                    repository.updateSessionExercise(b.copy(sortOrder = a.sortOrder, updatedAt = System.currentTimeMillis()))
                }.onFailure { error -> _state.update { it.copy(error = "Could not reorder: ${error.message}") } }
            }
        }
    }

    fun requestDiscard(show: Boolean) = _state.update { it.copy(showDiscardConfirm = show) }

    fun discardSession() {
        viewModelScope.launch {
            writeMutex.withLock {
                runCatching { repository.deleteDraftSession(sessionId) }
                    .onSuccess { deleted ->
                        if (deleted) {
                            _state.update { it.copy(showDiscardConfirm = false, sessionEnded = true) }
                        } else {
                            _state.update {
                                it.copy(
                                    showDiscardConfirm = false,
                                    error = "This workout is already completed and cannot be discarded.",
                                )
                            }
                        }
                    }
                    .onFailure { error -> _state.update { it.copy(error = "Could not discard: ${error.message}") } }
            }
        }
    }

    fun finishSession() {
        val current = _state.value
        val completedCount = WorkoutDraftPolicy.eligibleCompletedExercises(current.exercises).size
        if (completedCount == 0) {
            _state.update {
                it.copy(error = "No exercises were checked. Tick completed exercises before finishing, or discard the draft.")
            }
            return
        }
        viewModelScope.launch {
            writeMutex.withLock {
                runCatching {
                    val now = System.currentTimeMillis()
                    // Atomic transaction: validates >=1 checked exercise, removes unchecked rows,
                    // and marks the session COMPLETED together.
                    repository.finalizeSession(sessionId, now)
                        ?: error("No checked exercises were saved. Tick at least one before finishing.")
                    val sessions = repository.observeCompletedSessions().first()
                    val exercisesBySession = sessions.associate { session ->
                        session.sessionId to repository.getSessionExercises(session.sessionId)
                    }
                    val prs = WorkoutAnalytics.detectSessionPRs(sessionId, sessions, exercisesBySession)
                    val logs = exercisesBySession[sessionId].orEmpty()
                    FinishSummary(
                        completedCount = logs.count { WorkoutAnalytics.isUsable(it) },
                        prs = prs,
                    )
                }.onSuccess { summary ->
                    _state.update { it.copy(showFinishSummary = true, finishSummary = summary, error = null) }
                }.onFailure { error ->
                    _state.update { it.copy(error = "Could not finish workout: ${error.message}") }
                }
            }
        }
    }

    private fun persistExerciseUpdate(
        exerciseId: String,
        transform: (SessionExercise) -> SessionExercise,
    ) {
        viewModelScope.launch {
            writeMutex.withLock {
                runCatching {
                    val latest = repository.getSessionExercises(sessionId)
                        .firstOrNull { it.sessionExerciseId == exerciseId } ?: return@withLock
                    repository.updateSessionExercise(
                        transform(latest).copy(updatedAt = System.currentTimeMillis()),
                    )
                    _state.update { it.copy(error = null) }
                }.onFailure { error ->
                    _state.update { it.copy(error = "Save failed: ${error.message}") }
                }
            }
        }
    }

}
