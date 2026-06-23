package com.deepholistics.deepvitals.presentation.hydration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deepholistics.deepvitals.domain.model.HydrationEntry
import com.deepholistics.deepvitals.domain.repository.HydrationRepository
import com.deepholistics.deepvitals.domain.repository.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HydrationState(
    val todayIntakeMl: Int = 0,
    val goalMl: Int = 2000,
    val entries: List<HydrationEntry> = emptyList(),
    val streak: Int = 0,
    val isLoading: Boolean = true
)

@HiltViewModel
class HydrationViewModel @Inject constructor(
    private val hydrationRepository: HydrationRepository,
    private val healthRepository: HealthRepository,
    private val preferencesManager: com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
) : ViewModel() {

    private val _state = MutableStateFlow(HydrationState())
    val state: StateFlow<HydrationState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                hydrationRepository.getTodayIntake(),
                hydrationRepository.getTodayEntries(),
                healthRepository.getStreaks(),
                preferencesManager.waterTarget
            ) { intake, entries, streaks, target ->
                val streak = streaks?.hydrationStreak ?: 0
                
                HydrationState(
                    todayIntakeMl = intake,
                    goalMl = target,
                    entries = entries,
                    streak = streak,
                    isLoading = false
                )
            }.collect { newState ->
                _state.value = newState
                // Rule 4: Immediate streak update on achievement
                if (newState.todayIntakeMl >= newState.goalMl) {
                    healthRepository.checkGoalCompletion("hydration", newState.todayIntakeMl.toFloat())
                }
            }
        }
    }

    fun addWater(amountMl: Int) {
        viewModelScope.launch {
            hydrationRepository.addWater(amountMl)
        }
    }

    fun deleteWater(entry: HydrationEntry) {
        viewModelScope.launch {
            hydrationRepository.deleteEntry(entry)
        }
    }
}
