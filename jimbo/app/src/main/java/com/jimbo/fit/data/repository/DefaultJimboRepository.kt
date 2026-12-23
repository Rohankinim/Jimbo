package com.jimbo.fit.data.repository

import com.jimbo.fit.core.database.AttendanceDao
import com.jimbo.fit.core.database.BodyDao
import com.jimbo.fit.core.database.ExerciseDao
import com.jimbo.fit.core.database.ImportHistoryDao
import com.jimbo.fit.core.database.WorkoutPlanDao
import com.jimbo.fit.core.database.WorkoutSessionDao
import com.jimbo.fit.data.local.mappers.toDomain
import com.jimbo.fit.data.local.mappers.toEntity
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
import kotlinx.coroutines.flow.map

class DefaultJimboRepository(
    private val plans: WorkoutPlanDao,
    private val exercises: ExerciseDao,
    private val sessions: WorkoutSessionDao,
    private val body: BodyDao,
    private val attendance: AttendanceDao,
    private val imports: ImportHistoryDao,
) : JimboRepository {

    override fun observePlans(): Flow<List<WorkoutPlan>> =
        plans.observePlans().map { list -> list.map { it.toDomain() } }

    override suspend fun getPlan(planId: String): WorkoutPlan? = plans.getPlan(planId)?.toDomain()

    override suspend fun savePlanGraph(
        plan: WorkoutPlan,
        days: List<WorkoutDay>,
        exercises: List<PlannedExercise>,
        exerciseCatalog: List<Exercise>,
    ) = plans.insertPlanGraph(
        plan.toEntity(),
        days.map { it.toEntity() },
        exercises.map { it.toEntity() },
        exerciseCatalog.map { it.toEntity() },
    )

    override suspend fun replacePlanGraph(
        oldPlan: WorkoutPlan?,
        newPlan: WorkoutPlan,
        days: List<WorkoutDay>,
        exercises: List<PlannedExercise>,
        exerciseCatalog: List<Exercise>,
    ) = plans.replacePlanGraph(
        oldPlan?.toEntity(),
        newPlan.toEntity(),
        days.map { it.toEntity() },
        exercises.map { it.toEntity() },
        exerciseCatalog.map { it.toEntity() },
    )

    override suspend fun updatePlan(plan: WorkoutPlan) = plans.updatePlan(plan.toEntity())

    override suspend fun deletePlan(plan: WorkoutPlan) = plans.deletePlan(plan.toEntity())

    override fun observeDays(planId: String): Flow<List<WorkoutDay>> =
        plans.observeDays(planId).map { list -> list.map { it.toDomain() } }

    override suspend fun getDays(planId: String): List<WorkoutDay> =
        plans.getDays(planId).map { it.toDomain() }

    override fun observePlannedExercises(dayId: String): Flow<List<PlannedExercise>> =
        plans.observePlannedExercises(dayId).map { list -> list.map { it.toDomain() } }

    override suspend fun getPlannedExercises(dayId: String): List<PlannedExercise> =
        plans.getPlannedExercises(dayId).map { it.toDomain() }

    override suspend fun updatePlannedExercise(exercise: PlannedExercise) =
        plans.updatePlannedExercise(exercise.toEntity())

    override suspend fun deletePlannedExercise(exercise: PlannedExercise) =
        plans.deletePlannedExercise(exercise.toEntity())

    override fun observeExercises(): Flow<List<Exercise>> =
        exercises.observeExercises().map { list -> list.map { it.toDomain() } }

    override suspend fun getExercise(exerciseId: String): Exercise? =
        exercises.getExercise(exerciseId)?.toDomain()

    override suspend fun saveExercise(exercise: Exercise) = exercises.insertExercise(exercise.toEntity())

    override suspend fun updateExercise(exercise: Exercise) = exercises.updateExercise(exercise.toEntity())

    override suspend fun deleteExercise(exercise: Exercise) = exercises.deleteExercise(exercise.toEntity())

    override fun observeExerciseMuscles(exerciseId: String): Flow<List<ExerciseMuscle>> =
        exercises.observeMuscles(exerciseId).map { list -> list.map { it.toDomain() } }

    override suspend fun replaceExerciseMuscles(exerciseId: String, mappings: List<ExerciseMuscle>) =
        exercises.replaceExerciseMuscles(exerciseId, mappings.map { it.toEntity() })

    override fun observeActiveSession(): Flow<WorkoutSession?> =
        sessions.observeActiveSession().map { it?.toDomain() }

    override suspend fun getActiveSession(): WorkoutSession? =
        sessions.getActiveSession()?.toDomain()

    override fun observeSessions(): Flow<List<WorkoutSession>> =
        sessions.observeSessions().map { list -> list.map { it.toDomain() } }

    override fun observeCompletedSessions(): Flow<List<WorkoutSession>> =
        sessions.observeCompletedSessions().map { list -> list.map { it.toDomain() } }

    override suspend fun getCompletedExerciseLogs(): List<SessionExercise> =
        sessions.getCompletedExerciseLogs().map { it.toDomain() }

    override suspend fun getSession(sessionId: String): WorkoutSession? =
        sessions.getSession(sessionId)?.toDomain()

    override suspend fun createSession(
        session: WorkoutSession,
        exercises: List<SessionExercise>,
        sets: List<WorkoutSet>,
    ) = sessions.createSession(session.toEntity(), exercises.map { it.toEntity() }, sets.map { it.toEntity() })

    override suspend fun startExerciseLogSession(
        session: WorkoutSession,
        muscleGroups: List<SessionMuscleGroup>,
        exercises: List<SessionExercise>,
    ) = sessions.startSessionWithDetails(
        session = session.toEntity(),
        groups = muscleGroups.map { it.toEntity() },
        exercises = exercises.map { it.toEntity() },
    )

    override suspend fun finishSession(sessionId: String, completedAt: Long): WorkoutSession? =
        sessions.finishSession(sessionId, completedAt)?.toDomain()

    override suspend fun finalizeSession(sessionId: String, completedAt: Long): WorkoutSession? =
        sessions.finalizeSession(sessionId, completedAt)?.toDomain()

    override suspend fun cancelSession(sessionId: String, cancelledAt: Long): WorkoutSession? =
        sessions.cancelSession(sessionId, cancelledAt)?.toDomain()

    override suspend fun deleteDraftSession(sessionId: String): Boolean =
        sessions.deleteDraftSession(sessionId)

    override suspend fun updateSession(session: WorkoutSession) = sessions.updateSession(session.toEntity())

    override fun observeSessionExercises(sessionId: String): Flow<List<SessionExercise>> =
        sessions.observeSessionExercises(sessionId).map { list -> list.map { it.toDomain() } }

    override suspend fun getSessionExercises(sessionId: String): List<SessionExercise> =
        sessions.getSessionExercises(sessionId).map { it.toDomain() }

    override fun observeSessionMuscleGroups(sessionId: String): Flow<List<SessionMuscleGroup>> =
        sessions.observeSessionMuscleGroups(sessionId).map { list -> list.map { it.toDomain() } }

    override suspend fun getSessionMuscleGroups(sessionId: String): List<SessionMuscleGroup> =
        sessions.getSessionMuscleGroups(sessionId).map { it.toDomain() }

    override suspend fun saveSessionExercise(exercise: SessionExercise) =
        sessions.insertSessionExercise(exercise.toEntity())

    override suspend fun updateSessionExercise(exercise: SessionExercise) =
        sessions.updateSessionExercise(exercise.toEntity())

    override suspend fun deleteSessionExercise(exercise: SessionExercise) =
        sessions.deleteSessionExercise(exercise.toEntity())

    override fun observeSets(sessionExerciseId: String): Flow<List<WorkoutSet>> =
        sessions.observeSets(sessionExerciseId).map { list -> list.map { it.toDomain() } }

    override suspend fun saveSet(set: WorkoutSet) = sessions.insertSet(set.toEntity())

    override suspend fun updateSet(set: WorkoutSet) = sessions.updateSet(set.toEntity())

    override suspend fun deleteSet(set: WorkoutSet) = sessions.deleteSet(set.toEntity())

    override fun observeBodyWeights(): Flow<List<BodyWeightEntry>> =
        body.observeBodyWeights().map { list -> list.map { it.toDomain() } }

    override suspend fun saveBodyWeight(entry: BodyWeightEntry) = body.insertBodyWeight(entry.toEntity())

    override suspend fun updateBodyWeight(entry: BodyWeightEntry) = body.updateBodyWeight(entry.toEntity())

    override suspend fun deleteBodyWeight(entry: BodyWeightEntry) = body.deleteBodyWeight(entry.toEntity())

    override fun observeMeasurements(): Flow<List<BodyMeasurementEntry>> =
        body.observeMeasurements().map { list -> list.map { it.toDomain() } }

    override suspend fun saveMeasurement(entry: BodyMeasurementEntry) =
        body.insertMeasurement(entry.toEntity())

    override suspend fun updateMeasurement(entry: BodyMeasurementEntry) =
        body.updateMeasurement(entry.toEntity())

    override suspend fun deleteMeasurement(entry: BodyMeasurementEntry) =
        body.deleteMeasurement(entry.toEntity())

    override fun observeAttendance(): Flow<List<AttendanceEvent>> =
        attendance.observeAttendance().map { list -> list.map { it.toDomain() } }

    override suspend fun getAttendanceForDate(localDate: String): List<AttendanceEvent> =
        attendance.getAttendanceForDate(localDate).map { it.toDomain() }

    override suspend fun saveAttendance(event: AttendanceEvent) =
        attendance.insertAttendance(event.toEntity())

    override suspend fun updateAttendance(event: AttendanceEvent) =
        attendance.updateAttendance(event.toEntity())

    override suspend fun deleteAttendance(event: AttendanceEvent) =
        attendance.deleteAttendance(event.toEntity())

    override fun observeGymLocations(): Flow<List<GymLocation>> =
        attendance.observeGymLocations().map { list -> list.map { it.toDomain() } }

    override suspend fun saveGymLocation(location: GymLocation) =
        attendance.insertGymLocation(location.toEntity())

    override suspend fun updateGymLocation(location: GymLocation) =
        attendance.updateGymLocation(location.toEntity())

    override suspend fun deleteGymLocation(location: GymLocation) =
        attendance.deleteGymLocation(location.toEntity())

    override fun observeImportHistory(): Flow<List<ImportHistory>> =
        imports.observeImportHistory().map { list -> list.map { it.toDomain() } }

    override suspend fun recordImport(record: ImportHistory) = imports.insert(record.toEntity())
}
