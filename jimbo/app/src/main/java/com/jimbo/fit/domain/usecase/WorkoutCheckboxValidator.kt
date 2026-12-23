package com.jimbo.fit.domain.usecase

/** Displayed row values read when the completion checkbox is ticked. */
data class LoggedExerciseValues(
    val weightText: String,
    val repsText: String,
    val setsText: String,
    val notesText: String = "",
)

sealed interface CheckboxValidation {
    data class Valid(
        val weightLb: Double?,
        val reps: Int,
        val sets: Int,
        val notes: String?,
    ) : CheckboxValidation

    data class Invalid(val message: String) : CheckboxValidation
}

/**
 * Validates the displayed values before a checkbox tick saves actual performance.
 * Weight is optional (blank => null); when present it must be finite and non-negative.
 * Reps and sets are required positive integers.
 */
object WorkoutCheckboxValidator {
    fun validate(values: LoggedExerciseValues, exerciseName: String): CheckboxValidation {
        val weightText = values.weightText.trim()
        val weight: Double? = if (weightText.isEmpty()) {
            null
        } else {
            val parsed = weightText.toDoubleOrNull()
                ?: return CheckboxValidation.Invalid("Enter a valid non-negative weight for $exerciseName.")
            if (!parsed.isFinite() || parsed < 0.0) {
                return CheckboxValidation.Invalid("Enter a valid non-negative weight for $exerciseName.")
            }
            parsed
        }
        val reps = values.repsText.trim().toIntOrNull()
            ?.takeIf { it > 0 }
            ?: return CheckboxValidation.Invalid("Enter reps before marking $exerciseName completed.")
        val sets = values.setsText.trim().toIntOrNull()
            ?.takeIf { it > 0 }
            ?: return CheckboxValidation.Invalid("Enter at least 1 set for $exerciseName.")
        return CheckboxValidation.Valid(
            weightLb = weight,
            reps = reps,
            sets = sets,
            notes = values.notesText.trim().ifBlank { null },
        )
    }
}
