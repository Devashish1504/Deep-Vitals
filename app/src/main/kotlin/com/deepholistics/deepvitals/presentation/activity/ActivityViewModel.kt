package com.deepholistics.deepvitals.presentation.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deepholistics.deepvitals.domain.model.ActivityData
import com.deepholistics.deepvitals.domain.repository.ActivityRepository
import com.deepholistics.deepvitals.domain.repository.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ActivityState(
    val todayActivity: ActivityData? = null,
    val weeklyActivity: List<ActivityData> = emptyList(),
    val monthlyActivity: List<ActivityData> = emptyList(),
    val streak: Int = 0,
    val stepsTarget: Int = 10000,
    val isLoading: Boolean = true
)

@HiltViewModel
class ActivityViewModel @Inject constructor(
    private val activityRepository: ActivityRepository,
    private val healthRepository: HealthRepository,
    private val preferencesManager: com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
) : ViewModel() {

    private val _state = MutableStateFlow(ActivityState())
    val state: StateFlow<ActivityState> = _state.asStateFlow()

    init {
        loadActivityData()
    }

    private fun loadActivityData() {
        viewModelScope.launch {
            try {
                combine(
                    activityRepository.getTodayActivity(),
                    activityRepository.getCurrentWeekToDate(),
                    activityRepository.getCurrentMonthToDate(),
                    healthRepository.getStreaks(),
                    preferencesManager.stepsTarget
                ) { today, weekly, monthly, streaks, target ->
                    val streak = streaks?.stepsStreak ?: 0
                    
                    // Calculate average speed from distance and active minutes
                    val calculatedToday = today?.let {
                        val speed = if (it.activeMinutes > 0) {
                            it.distanceKm / (it.activeMinutes / 60.0f)
                        } else 0.0f
                        it.copy(averageSpeedKmh = speed.toFloat())
                    }

                    ActivityState(
                        todayActivity = calculatedToday,
                        weeklyActivity = weekly,
                        monthlyActivity = monthly,
                        streak = streak,
                        stepsTarget = target,
                        isLoading = false
                    )
                }.collect { newState ->
                    _state.value = newState
                    
                    // Rule 4: Immediate streak update on achievement
                    newState.todayActivity?.let {
                        if (it.totalSteps >= newState.stepsTarget) {
                            healthRepository.checkGoalCompletion("steps", it.totalSteps.toFloat())
                        }
                    }
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(isLoading = false)
            }
        }
    }
}
