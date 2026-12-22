package com.jimbo.fit.data.importer

import com.jimbo.fit.data.repository.JimboRepository
import com.jimbo.fit.domain.model.AttendanceEvent
import com.jimbo.fit.domain.model.BodyMeasurementEntry
import com.jimbo.fit.domain.model.BodyWeightEntry
import com.jimbo.fit.domain.model.Exercise
import com.jimbo.fit.domain.model.ExerciseMuscle
import com.jimbo.fit.domain.model.GymLocation
import com.jimbo.fit.domain.model.ImportHistory
import com.jimbo.fit.domain.model.PlannedExercise
import com.jimbo.fit.domain.model.SessionExercise
import com.jimbo.fit.domain.model.SessionMuscleGroup
import com.jimbo.fit.domain.model.WorkoutDay
import com.jimbo.fit.domain.model.WorkoutPlan
import com.jimbo.fit.domain.model.WorkoutSession
import com.jimbo.fit.domain.model.WorkoutSet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanImporterTest {
    @Test
    fun sampleImportSuppliesExerciseCatalogAndUniqueRowIds() = runTest {
        val repo = FakeRepository()
        val importer = PlanImporter(repo)
        val parsed = importer.parse(SamplePlanFixture.JSON)
        assertTrue(parsed is PlanImportResult.Valid)
        val valid = parsed as PlanImportResult.Valid

        val first = importer.import(valid, ImportMode.AS_NEW, null, SamplePlanFixture.JSON)
        assertTrue(first is PlanImportOutcome.Success)

        val secondParsed = importer.parse(SamplePlanFixture.JSON) as PlanImportResult.Valid
        val second = importer.import(secondParsed, ImportMode.AS_NEW, null, SamplePlanFixture.JSON)
        assertTrue(second is PlanImportOutcome.Success)

        assertTrue(repo.savedPlans.size == 2)
        assertTrue(repo.savedPlans.map { it.planId }.toSet().size == 2)
        val allDayIds = repo.savedDays.flatten().map { it.dayId }
        val allPlannedIds = repo.savedExercises.flatten().map { it.plannedExerciseId }
        assertEquals(allDayIds.size, allDayIds.toSet().size)
        assertEquals(allPlannedIds.size, allPlannedIds.toSet().size)
        assertTrue(repo.savedCatalog.flatten().all { it.exerciseId.isNotBlank() })
        assertTrue(repo.importHistory.size == 2)
        assertTrue(repo.importHistory.all { it.status == "SUCCESS" })
    }
}

private class FakeRepository : JimboRepository {
    val savedPlans = mutableListOf<WorkoutPlan>()
    val savedDays = mutableListOf<List<WorkoutDay>>()
    val savedExercises = mutableListOf<List<PlannedExercise>>()
    val savedCatalog = mutableListOf<List<Exercise>>()
    val importHistory = mutableListOf<ImportHistory>()
    private val plansFlow = MutableStateFlow<List<WorkoutPlan>>(emptyList())

    override fun observePlans(): Flow<List<WorkoutPlan>> = plansFlow
    override suspend fun getPlan(planId: String): WorkoutPlan? = savedPlans.firstOrNull { it.planId == planId }
    override suspend fun savePlanGraph(
        plan: WorkoutPlan,
        days: List<WorkoutDay>,
        exercises: List<PlannedExercise>,
        exerciseCatalog: List<Exercise>,
    ) {
        savedPlans += plan
        savedDays += days
        savedExercises += exercises
        savedCatalog += exerciseCatalog
        plansFlow.value = savedPlans.toList()
    }
    override suspend fun replacePlanGraph(
        oldPlan: WorkoutPlan?,
        newPlan: WorkoutPlan,
        days: List<WorkoutDay>,
        exercises: List<PlannedExercise>,
        exerciseCatalog: List<Exercise>,
    ) {
        savedPlans.removeAll { it.planId == newPlan.planId }
        savedPlans += newPlan
        savedDays += days
        savedExercises += exercises
        savedCatalog += exerciseCatalog
        plansFlow.value = savedPlans.toList()
    }
    override suspend fun recordImport(record: ImportHistory) { importHistory += record }

    override suspend fun updatePlan(plan: WorkoutPlan) = unsupported()
    override suspend fun deletePlan(plan: WorkoutPlan) = unsupported()
    override fun observeDays(planId: String): Flow<List<WorkoutDay>> = unsupported()
    override suspend fun getDays(planId: String): List<WorkoutDay> = unsupported()
    override fun observePlannedExercises(dayId: String): Flow<List<PlannedExercise>> = unsupported()
    override suspend fun getPlannedExercises(dayId: String): List<PlannedExercise> = unsupported()
    override suspend fun updatePlannedExercise(exercise: PlannedExercise) = unsupported()
    override suspend fun deletePlannedExercise(exercise: PlannedExercise) = unsupported()
    override fun observeExercises(): Flow<List<Exercise>> = unsupported()
    override suspend fun getExercise(exerciseId: String): Exercise? = unsupported()
    override suspend fun saveExercise(exercise: Exercise) = unsupported()
    override suspend fun updateExercise(exercise: Exercise) = unsupported()
    override suspend fun deleteExercise(exercise: Exercise) = unsupported()
    override fun observeExerciseMuscles(exerciseId: String): Flow<List<ExerciseMuscle>> = unsupported()
    override suspend fun replaceExerciseMuscles(exerciseId: String, mappings: List<ExerciseMuscle>) = unsupported()
    override fun observeActiveSession(): Flow<WorkoutSession?> = unsupported()
    override suspend fun getActiveSession(): WorkoutSession? = unsupported()
    override fun observeSessions(): Flow<List<WorkoutSession>> = unsupported()
    override fun observeCompletedSessions(): Flow<List<WorkoutSession>> = unsupported()
    override suspend fun getSession(sessionId: String): WorkoutSession? = unsupported()
    override suspend fun createSession(session: WorkoutSession, exercises: List<SessionExercise>, sets: List<WorkoutSet>) = unsupported()
    override suspend fun startExerciseLogSession(session: WorkoutSession, muscleGroups: List<SessionMuscleGroup>, exercises: List<SessionExercise>) = unsupported()
    override suspend fun finishSession(sessionId: String, completedAt: Long): WorkoutSession? = unsupported()
    override suspend fun cancelSession(sessionId: String, cancelledAt: Long): WorkoutSession? = unsupported()
    override suspend fun updateSession(session: WorkoutSession) = unsupported()
    override fun observeSessionExercises(sessionId: String): Flow<List<SessionExercise>> = unsupported()
    override suspend fun getSessionExercises(sessionId: String): List<SessionExercise> = unsupported()
    override fun observeSessionMuscleGroups(sessionId: String): Flow<List<SessionMuscleGroup>> = unsupported()
    override suspend fun getSessionMuscleGroups(sessionId: String): List<SessionMuscleGroup> = unsupported()
    override suspend fun saveSessionExercise(exercise: SessionExercise) = unsupported()
    override suspend fun updateSessionExercise(exercise: SessionExercise) = unsupported()
    override suspend fun deleteSessionExercise(exercise: SessionExercise) = unsupported()
    override fun observeSets(sessionExerciseId: String): Flow<List<WorkoutSet>> = unsupported()
    override suspend fun saveSet(set: WorkoutSet) = unsupported()
    override suspend fun updateSet(set: WorkoutSet) = unsupported()
    override suspend fun deleteSet(set: WorkoutSet) = unsupported()
    override fun observeBodyWeights(): Flow<List<BodyWeightEntry>> = unsupported()
    override suspend fun saveBodyWeight(entry: BodyWeightEntry) = unsupported()
    override suspend fun updateBodyWeight(entry: BodyWeightEntry) = unsupported()
    override suspend fun deleteBodyWeight(entry: BodyWeightEntry) = unsupported()
    override fun observeMeasurements(): Flow<List<BodyMeasurementEntry>> = unsupported()
    override suspend fun saveMeasurement(entry: BodyMeasurementEntry) = unsupported()
    override suspend fun updateMeasurement(entry: BodyMeasurementEntry) = unsupported()
    override suspend fun deleteMeasurement(entry: BodyMeasurementEntry) = unsupported()
    override fun observeAttendance(): Flow<List<AttendanceEvent>> = unsupported()
    override suspend fun getAttendanceForDate(localDate: String): List<AttendanceEvent> = unsupported()
    override suspend fun saveAttendance(event: AttendanceEvent) = unsupported()
    override suspend fun updateAttendance(event: AttendanceEvent) = unsupported()
    override suspend fun deleteAttendance(event: AttendanceEvent) = unsupported()
    override fun observeGymLocations(): Flow<List<GymLocation>> = unsupported()
    override suspend fun saveGymLocation(location: GymLocation) = unsupported()
    override suspend fun updateGymLocation(location: GymLocation) = unsupported()
    override suspend fun deleteGymLocation(location: GymLocation) = unsupported()
    override fun observeImportHistory(): Flow<List<ImportHistory>> = unsupported()

    private fun unsupported(): Nothing = throw UnsupportedOperationException("Not used in this test")
}
