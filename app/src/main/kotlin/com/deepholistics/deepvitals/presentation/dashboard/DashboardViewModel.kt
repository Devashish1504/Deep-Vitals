package com.deepholistics.deepvitals.presentation.dashboard

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deepholistics.deepvitals.domain.model.*
import com.deepholistics.deepvitals.domain.repository.*
import com.deepholistics.deepvitals.utils.MockDataProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.deepholistics.deepvitals.data.local.dao.NotificationDao
import com.deepholistics.deepvitals.presentation.sleep.SleepTrackingService
import org.json.JSONObject
import java.util.UUID

sealed class InsightsState {
    object Loading : InsightsState()
    data class Success(val insights: List<WellnessInsight>) : InsightsState()
    object Error : InsightsState()
}

data class DashboardState(
    val userName: String = "User",
    val healthScore: HealthScore = HealthScore(),
    val activityData: ActivityData = ActivityData(),
    val stepsGoal: Int = 10000,
    val todayCalories: Int = 0,
    val calorieGoal: Int = 2000,
    val todayWaterMl: Int = 0,
    val waterGoalMl: Int = 2000,
    val sleepData: SleepData = SleepData(),
    val sleepGoalHours: Float = 8f,
    val streaks: Streaks = Streaks(),
    val wellnessInsights: List<WellnessInsight> = emptyList(),
    val insightsState: InsightsState = InsightsState.Loading,
    val unreadNotifications: Int = 0,
    val isLoading: Boolean = true,
    val isSleepMode: Boolean = false,
    val activeDurationHours: Float = 0f
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val healthRepository: HealthRepository,
    private val activityRepository: ActivityRepository,
    private val nutritionRepository: NutritionRepository,
    private val hydrationRepository: HydrationRepository,
    private val authRepository: AuthRepository,
    private val notificationDao: NotificationDao,
    private val preferencesManager: com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    init {
        loadDashboardData()
    }

    private fun loadDashboardData() {
        viewModelScope.launch {
            val user = authRepository.getCurrentUser()
            val displayName = when {
                user != null && !user.name.isNullOrBlank() -> user.name
                user != null && !user.email.isNullOrBlank() -> user.email.substringBefore("@")
                else -> "User"
            }
            _state.update { it.copy(userName = displayName) }
        }

        viewModelScope.launch {
            preferencesManager.waterTarget.collect { target -> _state.update { it.copy(waterGoalMl = target) } }
        }
        viewModelScope.launch {
            preferencesManager.stepsTarget.collect { target -> _state.update { it.copy(stepsGoal = target) } }
        }
        viewModelScope.launch {
            preferencesManager.sleepTarget.collect { _ -> _state.update { it.copy(sleepGoalHours = 8.0f) } }
        }
        viewModelScope.launch {
            preferencesManager.calorieTarget.collect { target -> _state.update { it.copy(calorieGoal = target) } }
        }

        viewModelScope.launch {
            healthRepository.getTodayHealthScore().collect { score ->
                score?.let { s -> 
                    _state.update { it.copy(healthScore = s) } 
                    // Rule 11: Health Streak update
                    healthRepository.checkGoalCompletion("health", s.overallScore.toFloat())
                }
            }
        }

        viewModelScope.launch {
            activityRepository.getTodayActivity().collect { activity ->
                activity?.let { a -> _state.update { it.copy(activityData = a) } }
            }
        }

        viewModelScope.launch {
            nutritionRepository.getTodayCalories().collect { cal ->
                _state.update { it.copy(todayCalories = cal) }
            }
        }

        viewModelScope.launch {
            hydrationRepository.getTodayIntake().collect { ml ->
                _state.update { it.copy(todayWaterMl = ml) }
            }
        }

        viewModelScope.launch {
            combine(
                healthRepository.getSleepForDisplay(),
                preferencesManager.sleepStartTimestamp
            ) { sleep, startTs ->
                val active = sleep != null && sleep.wakeTime == "--:--"
                
                // One-time check for stale session on launch
                if (active && startTs > 0) {
                    val activeHours = (System.currentTimeMillis() - startTs) / (1000f * 60 * 60)
                    if (activeHours > 16) {
                        healthRepository.endSleep(System.currentTimeMillis())
                    }
                }

                _state.update { it.copy(
                    sleepData = sleep ?: SleepData(),
                    isSleepMode = active,
                    activeDurationHours = if (active) sleep?.durationHours ?: 0f else 0f
                )}
            }.collect()
        }

        viewModelScope.launch {
            healthRepository.getStreaks().collect { streaks ->
                _state.update { it.copy(streaks = streaks ?: Streaks()) }
            }
        }

        viewModelScope.launch {
            healthRepository.getWellnessInsights().collect { insights ->
                _state.update { it.copy(wellnessInsights = insights, isLoading = false) }
            }
        }

        viewModelScope.launch {
            notificationDao.getUnreadCount().collect { count ->
                _state.update { it.copy(unreadNotifications = count) }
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
            } else {
                healthRepository.endSleep(System.currentTimeMillis())
                context.stopService(intent)
            }
        }
    }

    fun refreshInsights() {
        viewModelScope.launch {
            _state.update { it.copy(insightsState = InsightsState.Loading) }
            val s = _state.value
            
            val steps = s.activityData.totalSteps
            val water = s.todayWaterMl
            val sleep = s.sleepData.durationHours
            val calories = s.todayCalories
            
            val stepsGoal = s.stepsGoal
            val waterGoal = s.waterGoalMl
            val sleepGoal = s.sleepGoalHours
            val calorieGoal = s.calorieGoal

            val prompt = """
                Generate 3 short personalized health insights based on today's real data:
                Steps so far: $steps (goal: $stepsGoal)
                Water intake: ${water}ml (goal: ${waterGoal}ml)
                Sleep last night: $sleep hours (goal: $sleepGoal)
                Calories today: $calories kcal (goal: $calorieGoal)

                For each metric generate one actionable insight.
                Keep each insight under 2 sentences.
                Be specific with numbers from the data.
                Be motivating and friendly not clinical.
                Return ONLY JSON:
                {
                  "insights": [
                    {"category": "Activity", "message": "..."},
                    {"category": "Hydration", "message": "..."},
                    {"category": "Sleep", "message": "..."}
                  ]
                }
            """.trimIndent()

            val result = healthRepository.generateAIResponse(
                messages = listOf(ChatMessage(
                    id = UUID.randomUUID().toString(),
                    content = prompt, 
                    isFromUser = true,
                    timestamp = System.currentTimeMillis()
                )),
                userContext = "Generating dashboard insights"
            )

            result.onSuccess { response ->
                try {
                    val obj = JSONObject(response)
                    val arr = obj.getJSONArray("insights")
                    val list = mutableListOf<WellnessInsight>()
                    for (i in 0 until arr.length()) {
                        val item = arr.getJSONObject(i)
                        list.add(WellnessInsight(
                            id = UUID.randomUUID().toString(),
                            category = when(item.getString("category")) {
                                "Activity" -> InsightCategory.ACTIVITY
                                "Hydration" -> InsightCategory.HYDRATION
                                "Sleep" -> InsightCategory.SLEEP
                                else -> InsightCategory.GENERAL
                            },
                            message = item.getString("message")
                        ))
                    }
                    _state.update { it.copy(wellnessInsights = list, insightsState = InsightsState.Success(list)) }
                } catch (e: Exception) {
                    _state.update { it.copy(insightsState = InsightsState.Error) }
                }
            }.onFailure {
                _state.update { it.copy(insightsState = InsightsState.Error) }
            }
        }
    }
}
