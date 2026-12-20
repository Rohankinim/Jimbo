package com.jimbo.fit.feature.workouts

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jimbo.fit.app.JimboApp
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class WorkoutsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as JimboApp).container.repository

    val plans = repository.observePlans().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )
}
