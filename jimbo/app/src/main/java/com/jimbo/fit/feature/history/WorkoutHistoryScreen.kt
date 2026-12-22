package com.jimbo.fit.feature.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jimbo.fit.app.JimboApp
import com.jimbo.fit.domain.model.WorkoutSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryEntry(
    val session: WorkoutSession,
    val muscleGroupNames: List<String>,
    val completedCount: Int,
    val skippedCount: Int,
)

class WorkoutHistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as JimboApp).container.repository

    private val _entries = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val entries: StateFlow<List<HistoryEntry>> = _entries.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeCompletedSessions().collect { sessions ->
                val loaded = sessions.map { session ->
                    val groups = repository.getSessionMuscleGroups(session.sessionId)
                        .map { it.muscleGroupName }
                    val exercises = repository.getSessionExercises(session.sessionId)
                    HistoryEntry(
                        session = session,
                        muscleGroupNames = groups,
                        completedCount = exercises.count { it.isCompleted && !it.isSkipped },
                        skippedCount = exercises.count { it.isSkipped },
                    )
                }
                _entries.update { loaded }
            }
        }
    }
}
