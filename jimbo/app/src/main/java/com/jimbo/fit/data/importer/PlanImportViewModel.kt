package com.jimbo.fit.data.importer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jimbo.fit.app.JimboApp
import com.jimbo.fit.domain.model.WorkoutPlan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlanImportUiState(
    val json: String = "",
    val result: PlanImportResult? = null,
    val plans: List<WorkoutPlan> = emptyList(),
    val selectedPlanId: String? = null,
    val message: String? = null,
)

class PlanImportViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as JimboApp).container.repository
    private val importer = PlanImporter(repository)

    private val _state = MutableStateFlow(PlanImportUiState())
    val state: StateFlow<PlanImportUiState> = _state.asStateFlow()

    init {
        repository.observePlans()
            .onEach { plans -> _state.update { it.copy(plans = plans) } }
            .launchIn(viewModelScope)
    }

    fun onJsonChange(value: String) = _state.update { it.copy(json = value, result = null, message = null) }

    fun loadSample() = onJsonChange(SamplePlanFixture.JSON)

    fun selectPlan(planId: String) = _state.update { it.copy(selectedPlanId = planId, message = null) }

    fun preview() = viewModelScope.launch {
        val result = importer.parse(_state.value.json)
        _state.update { it.copy(result = result, message = null) }
    }

    fun import(mode: ImportMode) = viewModelScope.launch {
        val current = _state.value
        val valid = current.result as? PlanImportResult.Valid
        if (valid == null) {
            _state.update { it.copy(message = "Preview a valid plan before importing.") }
            return@launch
        }
        val outcome = importer.import(valid, mode, current.selectedPlanId, current.json)
        val message = when (outcome) {
            is PlanImportOutcome.Success -> if (outcome.replaced) {
                "Plan replaced. Session history was preserved."
            } else {
                "Plan imported."
            }
            is PlanImportOutcome.Failure -> "Import failed: ${outcome.message}"
        }
        _state.update { it.copy(message = message) }
    }
}
