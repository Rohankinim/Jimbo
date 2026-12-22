package com.jimbo.fit.data.repository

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

/** Single local-data gateway. All writes are explicit; nothing is silently replaced. */
interface JimboRepository {
    fun observePlans(): Flow<List<WorkoutPlan>>
    suspend fun getPlan(planId: String): WorkoutPlan?
    suspend fun savePlanGraph(
        plan: WorkoutPlan,
        days: List<WorkoutDay>,
        exercises: List<PlannedExercise>,
        exerciseCatalog: List<Exercise> = emptyList(),
    )
    suspend fun replacePlanGraph(
        oldPlan: WorkoutPlan?,
        newPlan: WorkoutPlan,
        days: List<WorkoutDay>,
        exercises: List<PlannedExercise>,
        exerciseCatalog: List<Exercise> = emptyList(),
    )
    suspend fun updatePlan(plan: WorkoutPlan)
    suspend fun deletePlan(plan: WorkoutPlan)
    fun observeDays(planId: String): Flow<List<WorkoutDay>>
    suspend fun getDays(planId: String): List<WorkoutDay>
    fun observePlannedExercises(dayId: String): Flow<List<PlannedExercise>>
    suspend fun getPlannedExercises(dayId: String): List<PlannedExercise>
    suspend fun updatePlannedExercise(exercise: PlannedExercise)
    suspend fun deletePlannedExercise(exercise: PlannedExercise)

    fun observeExercises(): Flow<List<Exercise>>
    suspend fun getExercise(exerciseId: String): Exercise?
    suspend fun saveExercise(exercise: Exercise)
    suspend fun updateExercise(exercise: Exercise)
    suspend fun deleteExercise(exercise: Exercise)
    fun observeExerciseMuscles(exerciseId: String): Flow<List<ExerciseMuscle>>
    suspend fun replaceExerciseMuscles(exerciseId: String, mappings: List<ExerciseMuscle>)

    fun observeActiveSession(): Flow<WorkoutSession?>
    suspend fun getActiveSession(): WorkoutSession?
    fun observeSessions(): Flow<List<WorkoutSession>>
    fun observeCompletedSessions(): Flow<List<WorkoutSession>>
    suspend fun getSession(sessionId: String): WorkoutSession?
    suspend fun createSession(
        session: WorkoutSession,
        exercises: List<SessionExercise>,
        sets: List<WorkoutSet>,
    )
    suspend fun startExerciseLogSession(
        session: WorkoutSession,
        muscleGroups: List<SessionMuscleGroup>,
        exercises: List<SessionExercise>,
    )
    suspend fun finishSession(sessionId: String, completedAt: Long): WorkoutSession?
    suspend fun cancelSession(sessionId: String, cancelledAt: Long): WorkoutSession?
    suspend fun updateSession(session: WorkoutSession)
    fun observeSessionExercises(sessionId: String): Flow<List<SessionExercise>>
    suspend fun getSessionExercises(sessionId: String): List<SessionExercise>
    fun observeSessionMuscleGroups(sessionId: String): Flow<List<SessionMuscleGroup>>
    suspend fun getSessionMuscleGroups(sessionId: String): List<SessionMuscleGroup>
    suspend fun saveSessionExercise(exercise: SessionExercise)
    suspend fun updateSessionExercise(exercise: SessionExercise)
    suspend fun deleteSessionExercise(exercise: SessionExercise)
    fun observeSets(sessionExerciseId: String): Flow<List<WorkoutSet>>
    suspend fun saveSet(set: WorkoutSet)
    suspend fun updateSet(set: WorkoutSet)
    suspend fun deleteSet(set: WorkoutSet)

    fun observeBodyWeights(): Flow<List<BodyWeightEntry>>
    suspend fun saveBodyWeight(entry: BodyWeightEntry)
    suspend fun updateBodyWeight(entry: BodyWeightEntry)
    suspend fun deleteBodyWeight(entry: BodyWeightEntry)
    fun observeMeasurements(): Flow<List<BodyMeasurementEntry>>
    suspend fun saveMeasurement(entry: BodyMeasurementEntry)
    suspend fun updateMeasurement(entry: BodyMeasurementEntry)
    suspend fun deleteMeasurement(entry: BodyMeasurementEntry)

    fun observeAttendance(): Flow<List<AttendanceEvent>>
    suspend fun getAttendanceForDate(localDate: String): List<AttendanceEvent>
    suspend fun saveAttendance(event: AttendanceEvent)
    suspend fun updateAttendance(event: AttendanceEvent)
    suspend fun deleteAttendance(event: AttendanceEvent)
    fun observeGymLocations(): Flow<List<GymLocation>>
    suspend fun saveGymLocation(location: GymLocation)
    suspend fun updateGymLocation(location: GymLocation)
    suspend fun deleteGymLocation(location: GymLocation)

    fun observeImportHistory(): Flow<List<ImportHistory>>
    suspend fun recordImport(record: ImportHistory)
}
