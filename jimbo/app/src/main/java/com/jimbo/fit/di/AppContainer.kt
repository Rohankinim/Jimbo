package com.jimbo.fit.di

import android.content.Context
import com.jimbo.fit.core.database.JimboDatabase
import com.jimbo.fit.data.repository.DefaultJimboRepository
import com.jimbo.fit.data.repository.JimboRepository

/**
 * Manual dependency container (decision D-005). Created once per process by JimboApp.
 * Room opens lazily on first access, so constructing this on the main thread is safe.
 */
class AppContainer(context: Context) {
    private val database: JimboDatabase = JimboDatabase.build(context)

    val repository: JimboRepository = DefaultJimboRepository(
        plans = database.workoutPlanDao(),
        exercises = database.exerciseDao(),
        sessions = database.workoutSessionDao(),
        body = database.bodyDao(),
        attendance = database.attendanceDao(),
        imports = database.importHistoryDao(),
    )
}
