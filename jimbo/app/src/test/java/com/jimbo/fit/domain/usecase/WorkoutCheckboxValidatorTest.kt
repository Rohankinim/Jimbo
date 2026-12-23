package com.jimbo.fit.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutCheckboxValidatorTest {
    @Test
    fun validDisplayedValuesIncludingDecimalWeightAreAccepted() {
        val result = WorkoutCheckboxValidator.validate(
            LoggedExerciseValues("135.75", "8", "4", "  tight grip  "),
            "Bench Press",
        )
        assertTrue(result is CheckboxValidation.Valid)
        val valid = result as CheckboxValidation.Valid
        assertEquals(135.75, valid.weightLb)
        assertEquals(8, valid.reps)
        assertEquals(4, valid.sets)
        assertEquals("tight grip", valid.notes)
    }

    @Test
    fun blankWeightIsAllowedAndRemainsNull() {
        val result = WorkoutCheckboxValidator.validate(
            LoggedExerciseValues("  ", "10", "3", ""),
            "Pull Up",
        )
        assertTrue(result is CheckboxValidation.Valid)
        assertEquals(null, (result as CheckboxValidation.Valid).weightLb)
        assertEquals(null, result.notes)
    }

    @Test
    fun zeroWeightIsAllowed() {
        val result = WorkoutCheckboxValidator.validate(
            LoggedExerciseValues("0", "10", "3"),
            "Bodyweight Row",
        )
        assertTrue(result is CheckboxValidation.Valid)
        assertEquals(0.0, (result as CheckboxValidation.Valid).weightLb)
    }

    @Test
    fun invalidOrNegativeWeightIsRejectedWithExerciseName() {
        for (text in listOf("-5", "abc", "NaN", "Infinity")) {
            val result = WorkoutCheckboxValidator.validate(
                LoggedExerciseValues(text, "10", "3"),
                "Bench Press",
            )
            assertTrue(result is CheckboxValidation.Invalid)
            assertTrue((result as CheckboxValidation.Invalid).message.contains("Bench Press"))
        }
    }

    @Test
    fun missingOrNonPositiveRepsAndSetsAreRejected() {
        val missingReps = WorkoutCheckboxValidator.validate(
            LoggedExerciseValues("100", "", "3"),
            "Squat",
        )
        assertTrue(missingReps.messageContains("reps"))

        val zeroReps = WorkoutCheckboxValidator.validate(
            LoggedExerciseValues("100", "0", "3"),
            "Squat",
        )
        assertTrue(zeroReps.messageContains("reps"))

        val missingSets = WorkoutCheckboxValidator.validate(
            LoggedExerciseValues("100", "10", ""),
            "Squat",
        )
        assertTrue(missingSets.messageContains("set"))
    }

    private fun CheckboxValidation.messageContains(fragment: String): Boolean =
        this is CheckboxValidation.Invalid && message.contains(fragment, ignoreCase = true)
}
