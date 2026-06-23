package com.deepholistics.deepvitals.presentation.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

import com.deepholistics.deepvitals.domain.model.ActivityData
import com.deepholistics.deepvitals.domain.model.SleepData
import com.deepholistics.deepvitals.domain.model.WellnessReport
import com.deepholistics.deepvitals.domain.repository.ActivityRepository
import com.deepholistics.deepvitals.domain.repository.HealthRepository
import com.deepholistics.deepvitals.domain.repository.HydrationRepository
import com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class AnalyticsState(
    val selectedTab: Int = 0, // 0 = Weekly, 1 = Monthly
    val stepsData: List<ActivityData> = emptyList(),
    val waterData: List<com.deepholistics.deepvitals.data.local.entity.HydrationHistoryEntity> = emptyList(),
    val sleepData: List<com.deepholistics.deepvitals.domain.model.SleepData> = emptyList(),
    val stepsTarget: Int = 10000,
    val waterTarget: Int = 2000,
    val sleepTarget: Float = 8f,
    val calorieTarget: Int = 2000,
    val todaySteps: Int = 0,
    val todayWater: Int = 0,
    val todaySleep: Float = 0f,
    val todayCalories: Int = 0,
    val healthScore: com.deepholistics.deepvitals.domain.model.HealthScore = com.deepholistics.deepvitals.domain.model.HealthScore(),
    val wellnessReport: com.deepholistics.deepvitals.domain.model.WellnessReport? = null,
    val isLoadingReport: Boolean = false
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val activityRepository: ActivityRepository,
    private val hydrationRepository: HydrationRepository,
    private val healthRepository: HealthRepository,
    private val preferencesManager: PreferencesManager,
    private val nutritionRepository: com.deepholistics.deepvitals.domain.repository.NutritionRepository,
    private val hydrationHistoryDao: com.deepholistics.deepvitals.data.local.dao.HydrationHistoryDao
) : ViewModel() {
    private val _state = MutableStateFlow(AnalyticsState())
    val state: StateFlow<AnalyticsState> = _state.asStateFlow()

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    init {
        loadData()
    }

    fun setTab(index: Int) {
        _state.update { it.copy(selectedTab = index) }
        loadData()
    }

    fun refreshWellnessReport() {
        viewModelScope.launch {
            _state.update { it.copy(isLoadingReport = true) }
            healthRepository.generateWeeklyWellnessReport()
            _state.update { it.copy(isLoadingReport = false) }
        }
    }

    private fun loadData() {
        val tabIndex = _state.value.selectedTab
        viewModelScope.launch {
            combine(
                if (tabIndex == 0) activityRepository.getWeeklyActivity() else activityRepository.getMonthlyActivity(),
                activityRepository.getTodayActivity(),
                hydrationRepository.getTodayIntake(),
                healthRepository.getTodaySleep(),
                nutritionRepository.getTodayCalories(),
                preferencesManager.stepsTarget,
                preferencesManager.waterTarget,
                preferencesManager.sleepTarget,
                preferencesManager.calorieTarget,
                healthRepository.getWellnessReport(),
                hydrationHistoryDao.getLast30Days(),
                healthRepository.getTodayHealthScore()
            ) { args ->
                val historicalActivity = args[0] as List<ActivityData>
                val todayActivity = args[1] as? ActivityData ?: ActivityData()
                val todayWater = args[2] as Int
                val todaySleep = args[3] as? com.deepholistics.deepvitals.domain.model.SleepData ?: com.deepholistics.deepvitals.domain.model.SleepData()
                val todayCalories = args[4] as Int
                val stepsTarget = args[5] as Int
                val waterTarget = args[6] as Int
                val sleepTarget = args[7] as Float
                val calorieTarget = args[8] as Int
                val report = args[9] as? com.deepholistics.deepvitals.domain.model.WellnessReport
                val waterHistory = args[10] as List<com.deepholistics.deepvitals.data.local.entity.HydrationHistoryEntity>
                val score = args[11] as? com.deepholistics.deepvitals.domain.model.HealthScore ?: com.deepholistics.deepvitals.domain.model.HealthScore()

                AnalyticsState(
                    selectedTab = tabIndex,
                    stepsData = historicalActivity,
                    waterData = waterHistory,
                    todaySteps = todayActivity.totalSteps,
                    todayWater = todayWater,
                    todaySleep = todaySleep.durationHours,
                    todayCalories = todayCalories,
                    stepsTarget = stepsTarget,
                    waterTarget = waterTarget,
                    sleepTarget = sleepTarget,
                    calorieTarget = calorieTarget,
                    healthScore = score,
                    wellnessReport = report
                )
            }.collect { newState ->
                _state.value = newState
            }
        }
    }
}
