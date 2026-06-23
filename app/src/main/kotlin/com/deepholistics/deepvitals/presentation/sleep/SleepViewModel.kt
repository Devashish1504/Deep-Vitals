package com.deepholistics.deepvitals.presentation.sleep

import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deepholistics.deepvitals.domain.model.SleepData
import com.deepholistics.deepvitals.domain.repository.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SleepState(
    val todaySleep: SleepData? = null,
    val recentCompletedSleep: SleepData? = null,
    val weeklySleep: List<SleepData> = emptyList(),
    val isSleepMode: Boolean = false,
    val activeDurationHours: Float = 0f,
    val consistency: String = "Calculating...",
    val sleepTarget: Float = 8f,
    val isLoading: Boolean = true
)

@HiltViewModel
class SleepViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val healthRepository: HealthRepository,
    private val preferencesManager: com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
) : ViewModel() {

    private val _state = MutableStateFlow(SleepState())
    val state: StateFlow<SleepState> = _state.asStateFlow()

    init {
        loadSleepData()
    }

    private fun loadSleepData() {
        viewModelScope.launch {
            combine(
                healthRepository.getTodaySleep(),
                healthRepository.getMostRecentCompletedSleep(),
                healthRepository.getCurrentWeekSleep(),
                healthRepository.getSleepConsistency(),
                preferencesManager.sleepTarget,
                preferencesManager.sleepStartTimestamp
            ) { args ->
                val today = args[0] as? SleepData
                val recent = args[1] as? SleepData
                val weekly = args[2] as List<SleepData>
                val consistency = args[3] as String
                val target = args[4] as Float
                val startTs = args[5] as Long

                val isSleepMode = today != null && today.wakeTime == "--:--"
                
                // Stale check
                if (isSleepMode && startTs > 0) {
                    val activeHours = (System.currentTimeMillis() - startTs) / (1000f * 60 * 60)
                    if (activeHours > 16) {
                        healthRepository.endSleep(System.currentTimeMillis())
                    }
                }

                SleepState(
                    todaySleep = today,
                    recentCompletedSleep = recent,
                    weeklySleep = weekly,
                    isSleepMode = isSleepMode,
                    activeDurationHours = if (isSleepMode) today?.durationHours ?: 0f else 0f,
                    consistency = consistency,
                    sleepTarget = target,
                    isLoading = false
                )
            }.collect { newState ->
                _state.value = newState
            }
        }
    }

    fun toggleSleepMode(enabled: Boolean) {
        _state.update { it.copy(isSleepMode = enabled) }
        viewModelScope.launch {
            val intent = Intent(context, SleepTrackingService::class.java)
            if (enabled) {
                healthRepository.startSleep(System.currentTimeMillis())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                Toast.makeText(context, "Sleep tracking started", Toast.LENGTH_SHORT).show()
            } else {
                healthRepository.endSleep(System.currentTimeMillis())
                context.stopService(intent)
                Toast.makeText(context, "Sleep tracking stopped", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun forceEndSleep() {
        viewModelScope.launch {
            healthRepository.endSleep(System.currentTimeMillis())
            val intent = Intent(context, SleepTrackingService::class.java)
            context.stopService(intent)
            _state.update { it.copy(isSleepMode = false, activeDurationHours = 0f) }
            Toast.makeText(context, "Session force ended", Toast.LENGTH_SHORT).show()
        }
    }

    fun getQualityLabel(score: Int): String {
        return when {
            score <= 3 -> "Poor"
            score <= 6 -> "Fair"
            score <= 8 -> "Good"
            score <= 10 -> "Excellent"
            else -> "Oversleep"
        }
    }

    fun addManualSleep(startTime: Long, endTime: Long, date: String) {
        viewModelScope.launch {
            healthRepository.addManualSleep(startTime, endTime, date)
        }
    }
}
