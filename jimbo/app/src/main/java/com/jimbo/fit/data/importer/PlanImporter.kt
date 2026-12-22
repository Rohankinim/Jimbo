package com.jimbo.fit.data.importer

import com.jimbo.fit.data.repository.JimboRepository
import com.jimbo.fit.domain.model.ImportHistory
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.util.UUID

class PlanImporter(
    private val repository: JimboRepository,
    private val json: Json = defaultJson,
) {
    suspend fun parse(raw: String): PlanImportResult {
        if (raw.isBlank()) {
            return PlanImportResult.Invalid(listOf(ImportIssue("$", "Paste a workout plan JSON document first.")))
        }
        return try {
            val envelope = json.decodeFromString<PlanImportEnvelope>(raw)
            PlanImportValidator.validate(envelope)
        } catch (error: SerializationException) {
            PlanImportResult.Invalid(listOf(ImportIssue("$", "Invalid JSON: ${error.message ?: "unknown error"}")))
        } catch (error: Exception) {
            PlanImportResult.Invalid(listOf(ImportIssue("$", "Could not read JSON: ${error.message ?: error::class.simpleName ?: "unknown error"}")))
        }
    }

    suspend fun import(
        result: PlanImportResult.Valid,
        mode: ImportMode,
        existingPlanId: String?,
        originalJson: String,
    ): PlanImportOutcome {
        val existingPlan = if (mode == ImportMode.REPLACE) {
            if (existingPlanId.isNullOrBlank()) {
                return PlanImportOutcome.Failure("Select a plan to replace.")
            }
            repository.getPlan(existingPlanId)
                ?: return PlanImportOutcome.Failure("The selected plan no longer exists.")
        } else {
            null
        }

        val preview = result.preview
        val planToSave = if (mode == ImportMode.REPLACE && existingPlan != null) {
            preview.plan.copy(
                planId = existingPlan.planId,
                createdAt = existingPlan.createdAt,
                updatedAt = System.currentTimeMillis(),
            )
        } else {
            preview.plan
        }
        val daysToSave = preview.days.map { it.copy(planId = planToSave.planId) }

        return try {
            if (mode == ImportMode.REPLACE) {
                repository.replacePlanGraph(
                    oldPlan = existingPlan,
                    newPlan = planToSave,
                    days = daysToSave,
                    exercises = preview.exercises,
                    exerciseCatalog = preview.exerciseCatalog,
                )
            } else {
                repository.savePlanGraph(
                    plan = planToSave,
                    days = daysToSave,
                    exercises = preview.exercises,
                    exerciseCatalog = preview.exerciseCatalog,
                )
            }
            repository.recordImport(
                ImportHistory(
                    importId = UUID.randomUUID().toString(),
                    planId = planToSave.planId,
                    schemaVersion = planToSave.schemaVersion,
                    importedAt = System.currentTimeMillis(),
                    originalJson = originalJson,
                    status = "SUCCESS",
                    errorMessage = null,
                ),
            )
            PlanImportOutcome.Success(planToSave.planId, replaced = mode == ImportMode.REPLACE)
        } catch (error: Exception) {
            val detail = (error.message ?: error::class.simpleName ?: "Import failed.").take(500)
            runCatching {
                repository.recordImport(
                    ImportHistory(
                        importId = UUID.randomUUID().toString(),
                        planId = planToSave.planId,
                        schemaVersion = planToSave.schemaVersion,
                        importedAt = System.currentTimeMillis(),
                        originalJson = originalJson,
                        status = "FAILED",
                        errorMessage = detail,
                    ),
                )
            }
            PlanImportOutcome.Failure(detail)
        }
    }

    companion object {
        val defaultJson = Json {
            ignoreUnknownKeys = true
            isLenient = false
            explicitNulls = false
        }
    }
}
