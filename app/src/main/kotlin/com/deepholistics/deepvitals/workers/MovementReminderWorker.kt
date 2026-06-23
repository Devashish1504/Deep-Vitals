package com.deepholistics.deepvitals.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.deepholistics.deepvitals.data.local.dao.ActivityDao
import com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
import com.deepholistics.deepvitals.utils.InternalNotificationManager
import com.deepholistics.deepvitals.utils.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.*

@HiltWorker
class MovementReminderWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val activityDao: ActivityDao,
    private val preferencesManager: PreferencesManager,
    private val notificationManager: InternalNotificationManager
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)

        // Daytime only (8 AM to 8 PM)
        if (hour in 8..19) {
            // Rule 3: Stop reminders after goal is achieved
            val target = preferencesManager.stepsTarget.firstOrNull() ?: 10000
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val activity = activityDao.getActivityByDate(todayStr).firstOrNull()
            val steps = activity?.totalSteps ?: 0
            
            if (steps >= target) return Result.success()

            val message = when {
                steps < 2000 -> "Hey, your body needs movement! 🚶 Just a 10 minute walk will do wonders. Lace up and go!"
                steps in 2000..(target - 2000) -> "Good progress! 🚶 You are moving in the right direction. Keep walking!"
                else -> "So close to your goal! 🚶🔥 Just a few more steps and you will crush it today!"
            }
            
            notificationManager.sendReminder(
                context = context,
                title = "Movement Reminder",
                message = message,
                id = 1003,
                type = "ACTIVITY"
            )
        }
        
        return Result.success()
    }
}
