package com.jimbo.fit.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WorkoutPlanEntity::class,
        WorkoutDayEntity::class,
        PlannedExerciseEntity::class,
        ExerciseEntity::class,
        ExerciseMuscleEntity::class,
        WorkoutSessionEntity::class,
        SessionMuscleGroupEntity::class,
        SessionExerciseEntity::class,
        WorkoutSetEntity::class,
        BodyWeightEntryEntity::class,
        BodyMeasurementEntryEntity::class,
        GymLocationEntity::class,
        AttendanceEventEntity::class,
        ImportHistoryEntity::class,
        MonthlyProgressEntity::class,
    ],
    version = JIMBO_DATABASE_VERSION,
    exportSchema = true,
)
abstract class JimboDatabase : RoomDatabase() {
    abstract fun workoutPlanDao(): WorkoutPlanDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun bodyDao(): BodyDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun importHistoryDao(): ImportHistoryDao
    abstract fun monthlyProgressDao(): MonthlyProgressDao

    companion object {
        const val DATABASE_NAME = "jimbo.db"

        fun build(context: Context): JimboDatabase =
            Room.databaseBuilder(context.applicationContext, JimboDatabase::class.java, DATABASE_NAME)
                .addMigrations(*ALL_MIGRATIONS)
                .build()
    }
}
