package com.jimbo.fit.data.importer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jimbo.fit.app.JimboApp
import com.jimbo.fit.domain.model.PlannedExercise
import com.jimbo.fit.domain.model.WorkoutDay
import com.jimbo.fit.domain.model.WorkoutPlan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlanEditorUiState(
    val plan: WorkoutPlan? = null,
    val days: List<WorkoutDay> = emptyList(),
    val exercisesByDay: Map<String, List<PlannedExercise>> = emptyMap(),
    val message: String? = null,
)

class PlanEditorViewModel(
    application: Application,
    private val planId: String,
) : AndroidViewModel(application) {
    private val repository = (application as JimboApp).container.repository

    private val _state = MutableStateFlow(PlanEditorUiState())
    val state: StateFlow<PlanEditorUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val plan = repository.getPlan(planId)
            if (plan == null) {
                _state.update { it.copy(message = "Plan not found.") }
                return@launch
            }
            val days = repository.observeDays(planId).first()
            val byDay = linkedMapOf<String, List<PlannedExercise>>()
            days.forEach { day ->
                byDay[day.dayId] = repository.observePlannedExercises(day.dayId).first()
            }
            _state.update { it.copy(plan = plan, days = days, exercisesByDay = byDay) }
        }
    }

    fun updatePlanName(name: String) = _state.update { current ->
        current.copy(plan = current.plan?.copy(name = name, updatedAt = System.currentTimeMillis()))
    }

    fun updateExercise(id: String, transform: (PlannedExercise) -> PlannedExercise) = _state.update { current ->
        current.copy(
            exercisesByDay = current.exercisesByDay.mapValues { (_, list) ->
                list.map { if (it.plannedExerciseId == id) transform(it) else it }
            },
        )
    }

    fun save() = viewModelScope.launch {
        val current = _state.value
        val plan = current.plan ?: run {
            _state.update { it.copy(message = "Nothing to save.") }
            return@launch
        }
        repository.updatePlan(plan.copy(updatedAt = System.currentTimeMillis()))
        current.exercisesByDay.values.flatten().forEach { repository.updatePlannedExercise(it) }
        _state.update { it.copy(message = "Plan saved. Past sessions were not changed.") }
    }

    companion object {
        fun factory(application: Application, planId: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    PlanEditorViewModel(application, planId) as T
            }
    }
}
