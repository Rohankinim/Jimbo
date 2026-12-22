package com.jimbo.fit.data.importer

import org.junit.Assert.assertEquals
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
        assertEquals("day-arms-back", preview.days.first().dayId)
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
}