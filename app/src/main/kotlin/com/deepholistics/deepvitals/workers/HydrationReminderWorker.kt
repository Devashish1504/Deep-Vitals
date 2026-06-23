package com.deepholistics.deepvitals.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
import com.deepholistics.deepvitals.domain.repository.HydrationRepository
import com.deepholistics.deepvitals.utils.InternalNotificationManager
import com.deepholistics.deepvitals.utils.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.firstOrNull
import java.util.Calendar

@HiltWorker
class HydrationReminderWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val hydrationRepository: HydrationRepository,
    private val preferencesManager: PreferencesManager,
    private val notificationManager: InternalNotificationManager
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)

        // Only remind between 8 AM and 10 PM
        if (hour in 8..21) {
            // Rule 3: Stop reminders after goal is achieved
            val target = preferencesManager.waterTarget.firstOrNull() ?: 2000
            val intake = hydrationRepository.getTodayIntake().firstOrNull() ?: 0
            
            if (intake >= target) return Result.success()

            val message = when {
                intake < 500 -> "Hey! Your body is waiting for water 💧 Just one glass right now. You got this!"
                intake in 500..(target - 500) -> "Great progress on hydration! 💧 You are moving in the right direction. Keep sipping!"
                else -> "Almost there! 💧 Just a little more water and you will hit your goal today!"
            }

            notificationManager.sendReminder(
                context = context,
                title = "Hydration Reminder",
                message = message,
                id = 1001,
                type = "HYDRATION"
            )
        }
        
        return Result.success()
    }
}
