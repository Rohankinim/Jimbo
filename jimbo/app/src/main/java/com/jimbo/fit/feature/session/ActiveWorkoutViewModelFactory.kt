package com.jimbo.fit.feature.session

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class ActiveWorkoutViewModelFactory(
    private val application: Application,
    private val sessionId: String,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ActiveWorkoutViewModel::class.java)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        return ActiveWorkoutViewModel(application, sessionId) as T
    }
}
