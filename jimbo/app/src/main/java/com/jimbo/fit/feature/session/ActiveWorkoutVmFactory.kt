package com.jimbo.fit.feature.session

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class ActiveWorkoutVmFactory(
    private val application: Application,
    private val sessionId: String,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return ActiveWorkoutViewModel(application, sessionId) as T
    }
}
