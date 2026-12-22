package com.jimbo.fit

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jimbo.fit.core.database.JimboDatabase
import com.jimbo.fit.data.importer.ImportMode
import com.jimbo.fit.data.importer.PlanImporter
import com.jimbo.fit.data.importer.SamplePlanFixture
import com.jimbo.fit.data.repository.DefaultJimboRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlanImportPersistenceTest {
    @Test
    fun samplePlanImportsTwiceAndCanBeReplacedWithoutForeignKeyErrors() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            JimboDatabase::class.java,
        ).allowMainThreadQueries().build()
        try {
            val repository = DefaultJimboRepository(
                plans = db.workoutPlanDao(),
                exercises = db.exerciseDao(),
                sessions = db.workoutSessionDao(),
                body = db.bodyDao(),
                attendance = db.attendanceDao(),
                imports = db.importHistoryDao(),
            )
            val importer = PlanImporter(repository)
            val parsed = importer.parse(SamplePlanFixture.JSON)
            assertTrue(parsed is com.jimbo.fit.data.importer.PlanImportResult.Valid)

            val first = importer.import(parsed as com.jimbo.fit.data.importer.PlanImportResult.Valid, ImportMode.AS_NEW, null, SamplePlanFixture.JSON)
            assertTrue(first is com.jimbo.fit.data.importer.PlanImportOutcome.Success)
            val firstId = (first as com.jimbo.fit.data.importer.PlanImportOutcome.Success).planId

            val parsed2 = importer.parse(SamplePlanFixture.JSON) as com.jimbo.fit.data.importer.PlanImportResult.Valid
            val second = importer.import(parsed2, ImportMode.AS_NEW, null, SamplePlanFixture.JSON)
            assertTrue(second is com.jimbo.fit.data.importer.PlanImportOutcome.Success)

            val parsed3 = importer.parse(SamplePlanFixture.JSON) as com.jimbo.fit.data.importer.PlanImportResult.Valid
            val replaced = importer.import(parsed3, ImportMode.REPLACE, firstId, SamplePlanFixture.JSON)
            assertTrue(replaced is com.jimbo.fit.data.importer.PlanImportOutcome.Success)

            assertEquals(2, repository.observePlans().first().size)
            assertEquals(5, repository.observeDays(firstId).first().size)
            assertEquals(34, repository.observeDays(firstId).first().sumOf { repository.getPlannedExercises(it.dayId).size })
            assertEquals(34, repository.observeExercises().first().size)
            assertEquals(3, repository.observeImportHistory().first().size)
        } finally {
            db.close()
        }
    }
}
