package com.jimbo.fit.app

import android.app.Application
import com.jimbo.fit.di.AppContainer

/** Application entry point and owner of the manual DI container. */
class JimboApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
