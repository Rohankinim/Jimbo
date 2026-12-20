package com.jimbo.fit.data.importer

import kotlinx.serialization.Serializable

/**
 * Proposed phase-1 interchange format. Fields are nullable so the validator can
 * report precise, field-level errors instead of relying on serialization failures.
 */
@Serializable
data class PlanImportEnvelope(
    val schemaVersion: Int? = null,
    val planName: String? = null,
    val days: List<PlanImportDayDto>? = null,
)

@Serializable
data class PlanImportDayDto(
    val dayId: String? = null,
    val name: String? = null,
    val order: Int? = null,
    val exercises: List<PlanImportExerciseDto>? = null,
)

@Serializable
data class PlanImportExerciseDto(
    val exerciseId: String? = null,
    val name: String? = null,
    val order: Int? = null,
    val sets: Int? = null,
    val repRange: PlanImportRepRangeDto? = null,
    val targetWeightLb: Double? = null,
    val targetDurationSeconds: Int? = null,
    val targetDistanceMeters: Double? = null,
    val notes: String? = null,
)

@Serializable
data class PlanImportRepRangeDto(
    val min: Int? = null,
    val max: Int? = null,
)
