package com.jimbo.fit.data.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanImportValidatorTest {
    @Test
    fun validFixtureProducesPreview() {
        val envelope = PlanImporter.defaultJson.decodeFromString<PlanImportEnvelope>(SamplePlanFixture.JSON)
        val result = PlanImportValidator.validate(envelope)

        assertTrue(result is PlanImportResult.Valid)
        val preview = (result as PlanImportResult.Valid).preview
        assertEquals("Kini's Workout", preview.plan.name)
        assertEquals(2, preview.plan.schemaVersion)
        assertEquals(5, preview.days.size)
        assertEquals(34, preview.exercises.size)
        assertEquals("Arms + Back", preview.days.first().name)
        assertTrue(preview.exercises.all { it.dayId in preview.days.map { day -> day.dayId } })
        assertEquals(34, preview.exerciseCatalog.size)
        assertTrue(preview.exercises.all { it.plannedExerciseId.isNotBlank() })
        assertEquals(preview.days.map { it.dayId }.toSet().size, preview.days.size)
    }

    @Test
    fun duplicateDayIdIsRejected() {
        val json = """
            {"schemaVersion":1,"planName":"Dupes","days":[
              {"dayId":"d","name":"A","order":1,"exercises":[]},
              {"dayId":"d","name":"B","order":2,"exercises":[]}
            ]}
        """.trimIndent()
        val envelope = PlanImporter.defaultJson.decodeFromString<PlanImportEnvelope>(json)
        val result = PlanImportValidator.validate(envelope)

        assertTrue(result is PlanImportResult.Invalid)
        assertTrue((result as PlanImportResult.Invalid).issues.any { it.message.contains("Duplicate day ID") })
    }

    @Test
    fun duplicateExerciseIdIsRejected() {
        val json = """
            {"schemaVersion":1,"planName":"Dupes","days":[{"dayId":"d","name":"A","order":1,
            "exercises":[
              {"exerciseId":"x","name":"One","order":1,"sets":3},
              {"exerciseId":"x","name":"Two","order":2,"sets":3}
            ]}]}
        """.trimIndent()
        val envelope = PlanImporter.defaultJson.decodeFromString<PlanImportEnvelope>(json)
        val result = PlanImportValidator.validate(envelope)

        assertTrue(result is PlanImportResult.Invalid)
        val issues = (result as PlanImportResult.Invalid).issues
        assertTrue(issues.any { it.path.contains("exerciseId") && it.message.contains("Duplicate") })
    }

    @Test
    fun invalidRepRangeIsRejected() {
        val json = """
            {"schemaVersion":1,"planName":"Bad range","days":[{"dayId":"d","name":"A","order":1,
            "exercises":[{"exerciseId":"x","name":"One","order":1,"sets":3,"repRange":{"min":12,"max":8}}]}]}
        """.trimIndent()
        val envelope = PlanImporter.defaultJson.decodeFromString<PlanImportEnvelope>(json)
        val result = PlanImportValidator.validate(envelope)

        assertTrue(result is PlanImportResult.Invalid)
        assertTrue((result as PlanImportResult.Invalid).issues.any { it.path == "\$.days[0].exercises[0].repRange" })
    }

    @Test
    fun unsupportedSchemaVersionIsRejected() {
        val json = """{"schemaVersion":3,"planName":"Future","days":[]}"""
        val envelope = PlanImporter.defaultJson.decodeFromString<PlanImportEnvelope>(json)
        val result = PlanImportValidator.validate(envelope)

        assertTrue(result is PlanImportResult.Invalid)
        assertTrue((result as PlanImportResult.Invalid).issues.any { it.path == "\$.schemaVersion" })
    }

    @Test
    fun decimalTargetWeightImportsAndMissingRemainsNull() {
        val json = """
            {"schemaVersion":2,"planName":"Weights","days":[{"dayId":"d","name":"A","order":1,
            "exercises":[
              {"exerciseId":"a","name":"Bench","order":1,"sets":3,"repRange":{"min":10,"max":10},"targetWeightLb":42.5},
              {"exerciseId":"b","name":"Row","order":2,"sets":3,"repRange":{"min":10,"max":12}}
            ]}]}
        """.trimIndent()
        val envelope = PlanImporter.defaultJson.decodeFromString<PlanImportEnvelope>(json)
        val result = PlanImportValidator.validate(envelope)

        assertTrue(result is PlanImportResult.Valid)
        val exercises = (result as PlanImportResult.Valid).preview.exercises
        assertEquals(42.5, exercises[0].targetWeightLb!!, 0.0001)
        assertNull(exercises[1].targetWeightLb)
    }

    @Test
    fun zeroAndNegativeTargetWeightAreRejected() {
        val json = """
            {"schemaVersion":2,"planName":"Bad weights","days":[{"dayId":"d","name":"A","order":1,
            "exercises":[
              {"exerciseId":"a","name":"Bench","order":1,"sets":3,"targetWeightLb":0},
              {"exerciseId":"b","name":"Row","order":2,"sets":3,"targetWeightLb":-5}
            ]}]}
        """.trimIndent()
        val envelope = PlanImporter.defaultJson.decodeFromString<PlanImportEnvelope>(json)
        val result = PlanImportValidator.validate(envelope)

        assertTrue(result is PlanImportResult.Invalid)
        val issues = (result as PlanImportResult.Invalid).issues
        assertTrue(issues.any { it.path == "\$.days[0].exercises[0].targetWeightLb" })
        assertTrue(issues.any { it.path == "\$.days[0].exercises[1].targetWeightLb" })
    }

    @Test
    fun legacyJsonWithoutTargetWeightRemainsCompatible() {
        val json = """
            {"schemaVersion":1,"planName":"Legacy","days":[{"dayId":"d","name":"A","order":1,
            "exercises":[{"exerciseId":"x","name":"Curl","order":1,"sets":3,"repRange":{"min":10,"max":12}}]}]}
        """.trimIndent()
        val envelope = PlanImporter.defaultJson.decodeFromString<PlanImportEnvelope>(json)
        val result = PlanImportValidator.validate(envelope)

        assertTrue(result is PlanImportResult.Valid)
        val ex = (result as PlanImportResult.Valid).preview.exercises.single()
        assertNull(ex.targetWeightLb)
        assertEquals(10, ex.repMin)
        assertEquals(12, ex.repMax)
    }
}
