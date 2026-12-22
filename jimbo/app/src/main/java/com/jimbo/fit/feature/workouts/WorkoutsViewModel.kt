package com.jimbo.fit.feature.workouts

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jimbo.fit.app.JimboApp
import com.jimbo.fit.domain.model.PlannedExercise
import com.jimbo.fit.domain.model.WorkoutDay
import com.jimbo.fit.domain.model.WorkoutPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class PlanWithContent(
    val plan: WorkoutPlan,
    val days: List<WorkoutDay>,
    val exercises: List<PlannedExercise>,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class WorkoutsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as JimboApp).container.repository

    val state: StateFlow<List<PlanWithContent>> = repository.observePlans()
        .flatMapLatest { plans -> observePlanContents(plans) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private fun observePlanContents(plans: List<WorkoutPlan>): Flow<List<PlanWithContent>> {
        if (plans.isEmpty()) return flowOf(emptyList())
        return combine(*plans.map { observePlanContent(it) }.toTypedArray()) { values -> values.toList() }
    }

    private fun observePlanContent(plan: WorkoutPlan): Flow<PlanWithContent> =
        repository.observeDays(plan.planId).flatMapLatest { days ->
            if (days.isEmpty()) {
                flowOf(PlanWithContent(plan, days, emptyList()))
            } else {
                combine(*days.map { repository.observePlannedExercises(it.dayId) }.toTypedArray()) { exerciseLists ->
                    PlanWithContent(plan, days, exerciseLists.toList().flatten())
                }
            }
        }
}
