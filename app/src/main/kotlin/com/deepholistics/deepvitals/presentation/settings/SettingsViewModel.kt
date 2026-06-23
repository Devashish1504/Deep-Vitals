package com.deepholistics.deepvitals.presentation.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
import com.deepholistics.deepvitals.domain.model.*
import com.deepholistics.deepvitals.domain.repository.*
import com.deepholistics.deepvitals.workers.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import com.deepholistics.deepvitals.utils.PdfExportUtil

data class SettingsState(
    val notificationsEnabled: Boolean = true,
    val isDarkMode: Boolean = true,
    val isExporting: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesManager: PreferencesManager,
    private val authRepository: AuthRepository,
    private val healthRepository: HealthRepository,
    private val activityRepository: ActivityRepository,
    private val nutritionRepository: NutritionRepository,
    private val hydrationRepository: HydrationRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                preferencesManager.isDarkMode,
                preferencesManager.isNotificationsEnabled
            ) { isDark, notifEnabled ->
                SettingsState(
                    isDarkMode = isDark,
                    notificationsEnabled = notifEnabled
                )
            }.collect { newState ->
                _state.value = newState
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setDarkMode(enabled)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setNotificationsEnabled(enabled)
            if (enabled) {
                scheduleAllReminders()
            } else {
                cancelAllReminders()
            }
        }
    }

    private fun scheduleAllReminders() {
        val workManager = WorkManager.getInstance(context)

        // Water Reminder
        val waterRequest = PeriodicWorkRequestBuilder<HydrationReminderWorker>(2, TimeUnit.HOURS)
            .addTag("water_reminder")
            .build()
        workManager.enqueueUniquePeriodicWork("WaterReminder", ExistingPeriodicWorkPolicy.KEEP, waterRequest)

        // Meal Reminders
        scheduleMealReminder("BreakfastReminder", 8, 0, "Don't skip breakfast!")
        scheduleMealReminder("LunchReminder", 13, 0, "Time for lunch. Log your meal.")
        scheduleMealReminder("DinnerReminder", 19, 0, "Dinner time. Stay on track.")

        // Movement Reminder
        val movementRequest = PeriodicWorkRequestBuilder<MovementReminderWorker>(2, TimeUnit.HOURS)
            .addTag("movement_reminder")
            .build()
        workManager.enqueueUniquePeriodicWork("MovementReminder", ExistingPeriodicWorkPolicy.KEEP, movementRequest)

        // Streak & Reset Worker (Midnight)
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 0)
        }
        val delay = calendar.timeInMillis - System.currentTimeMillis()
        val resetRequest = PeriodicWorkRequestBuilder<DailyResetWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(if (delay > 0) delay else 0, TimeUnit.MILLISECONDS)
            .addTag("daily_reset")
            .build()
        workManager.enqueueUniquePeriodicWork("DailyReset", ExistingPeriodicWorkPolicy.REPLACE, resetRequest)
    }

    private fun scheduleMealReminder(name: String, hour: Int, minute: Int, message: String) {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        val delay = calendar.timeInMillis - System.currentTimeMillis()

        val data = workDataOf("message" to message)

        val request = PeriodicWorkRequestBuilder<MealReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag("meal_reminder")
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(name, ExistingPeriodicWorkPolicy.REPLACE, request)
    }

    private fun cancelAllReminders() {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelAllWorkByTag("water_reminder")
        workManager.cancelAllWorkByTag("meal_reminder")
        workManager.cancelAllWorkByTag("movement_reminder")
        workManager.cancelUniqueWork("WaterReminder")
        workManager.cancelUniqueWork("BreakfastReminder")
        workManager.cancelUniqueWork("LunchReminder")
        workManager.cancelUniqueWork("DinnerReminder")
        workManager.cancelUniqueWork("MovementReminder")
    }

    fun exportData() {
        viewModelScope.launch {
            _state.update { it.copy(isExporting = true) }
            
            val user = authRepository.getCurrentUser() ?: User(name = "User")
            val activity = activityRepository.getTodayActivity().firstOrNull() ?: ActivityData()
            val hydration = hydrationRepository.getTodayIntake().firstOrNull() ?: 0
            val nutritionEntries = nutritionRepository.getTodayEntries().firstOrNull() ?: emptyList()
            val sleep = healthRepository.getTodaySleep().firstOrNull() ?: SleepData()
            val biomarkers = healthRepository.getBiomarkers().firstOrNull() ?: emptyList()
            val wellnessReport = healthRepository.getWellnessReport().firstOrNull()

            PdfExportUtil.generateHealthReport(
                context = context,
                user = user,
                activity = activity,
                hydrationMl = hydration,
                nutritionEntries = nutritionEntries,
                sleep = sleep,
                biomarkers = biomarkers,
                wellnessReport = wellnessReport
            )
            
            _state.update { it.copy(isExporting = false) }
        }
    }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            // Delete all health data from repositories
            healthRepository.deleteAllData()
            
            // Reset preferences
            preferencesManager.clearAll()
            
            // Cancel all background work
            cancelAllReminders()
            
            // Delete account from Auth (includes Firestore deletion)
            authRepository.deleteAccount()

            onComplete()
        }
    }

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onComplete()
        }
    }
}
