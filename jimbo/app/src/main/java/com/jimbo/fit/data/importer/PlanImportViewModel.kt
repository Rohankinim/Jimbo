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
    val isBusy: Boolean = false,
    val importedPlanId: String? = null,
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

    fun onJsonChange(value: String) = _state.update {
        it.copy(json = value, result = null, message = null, importedPlanId = null)
    }

    fun loadSample() = onJsonChange(SamplePlanFixture.JSON)

    fun selectPlan(planId: String) = _state.update { it.copy(selectedPlanId = planId, message = null) }

    fun preview() = viewModelScope.launch {
        _state.update { it.copy(isBusy = true, message = null, importedPlanId = null) }
        val result = runCatching { importer.parse(_state.value.json) }
            .getOrElse { PlanImportResult.Invalid(listOf(ImportIssue("$", it.message ?: "Preview failed."))) }
        _state.update { it.copy(result = result, isBusy = false) }
    }

    fun import(mode: ImportMode) = viewModelScope.launch {
        val current = _state.value
        val valid = current.result as? PlanImportResult.Valid
        if (valid == null) {
            _state.update { it.copy(message = "Preview a valid plan before importing.") }
            return@launch
        }
        if (mode == ImportMode.REPLACE && current.selectedPlanId.isNullOrBlank()) {
            _state.update { it.copy(message = "Select a plan to replace.") }
            return@launch
        }
        _state.update { it.copy(isBusy = true, message = null) }
        val outcome = runCatching { importer.import(valid, mode, current.selectedPlanId, current.json) }
            .getOrElse { PlanImportOutcome.Failure(it.message ?: "Import failed.") }
        when (outcome) {
            is PlanImportOutcome.Success -> _state.update {
                it.copy(
                    isBusy = false,
                    importedPlanId = outcome.planId,
                    message = if (outcome.replaced) {
                        "Plan replaced successfully. Session history was preserved."
                    } else {
                        "Plan imported successfully."
                    },
                )
            }
            is PlanImportOutcome.Failure -> _state.update {
                it.copy(isBusy = false, importedPlanId = null, message = "Import failed: ${outcome.message}")
            }
        }
    }
}
