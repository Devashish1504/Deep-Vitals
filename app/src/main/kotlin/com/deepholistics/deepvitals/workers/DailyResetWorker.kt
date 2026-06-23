package com.deepholistics.deepvitals.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import com.deepholistics.deepvitals.data.local.dao.*
import com.deepholistics.deepvitals.data.local.entity.StreakEntity
import com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
import com.deepholistics.deepvitals.domain.repository.ActivityRepository
import com.deepholistics.deepvitals.domain.repository.HealthRepository
import kotlinx.coroutines.flow.firstOrNull
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.text.SimpleDateFormat

@HiltWorker
class DailyResetWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val hydrationRepository: com.deepholistics.deepvitals.domain.repository.HydrationRepository,
    private val nutritionDao: NutritionDao,
    private val activityRepository: ActivityRepository,
    private val healthRepository: HealthRepository,
    private val streakDao: StreakDao,
    private val preferencesManager: PreferencesManager
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val now = System.currentTimeMillis()
            val calendar = Calendar.getInstance().apply { timeInMillis = now }
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)
            
            // Streak Logic
            val streaks = streakDao.getStreaks().firstOrNull() ?: StreakEntity()
            
            // If goal was not met yesterday, reset streak to 0
            val newHydrationStreak = if (streaks.todayHydrationGoalAchieved) streaks.hydrationStreak else 0
            val newStepsStreak = if (streaks.todayStepsGoalAchieved) streaks.stepsStreak else 0
            val newCalorieStreak = if (streaks.todayCalorieGoalAchieved) streaks.calorieStreak else 0
            val newHealthStreak = if (streaks.todayHealthGoalAchieved) streaks.healthStreak else 0
            
            streakDao.insertStreak(StreakEntity(
                id = 1,
                hydrationStreak = newHydrationStreak,
                stepsStreak = newStepsStreak,
                calorieStreak = newCalorieStreak,
                healthStreak = newHealthStreak,
                todayHydrationGoalAchieved = false,
                todayStepsGoalAchieved = false,
                todayCalorieGoalAchieved = false,
                todayHealthGoalAchieved = false,
                lastUpdatedDate = todayStr
            ))

            // Archive EVERYTHING currently in active tables before clearing
            hydrationRepository.archiveTodayHydration()
            activityRepository.archiveActivityBefore(todayStr)
            healthRepository.deleteTodaySleep()

            // Reset after archiving
            hydrationRepository.deleteAll()
            nutritionDao.deleteAll()

            // Reset notification flags
            preferencesManager.setHydrationGoalNotified(false)
            preferencesManager.setStepsGoalNotified(false)

            // Weekly Wellness Report Trigger (Every Sunday midnight / Monday 00:00)
            if (calendar.get(Calendar.DAY_OF_WEEK) == Calendar.MONDAY) {
                healthRepository.generateWeeklyWellnessReport()
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
