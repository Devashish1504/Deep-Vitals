package com.deepholistics.deepvitals.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.deepholistics.deepvitals.domain.model.MealType
import com.deepholistics.deepvitals.domain.repository.NutritionRepository
import com.deepholistics.deepvitals.utils.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.firstOrNull

@HiltWorker
class MealReminderWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val nutritionRepository: NutritionRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val messageFromInput = inputData.getString("message")
        
        // If message is null, it might be a general check or fallback
        if (messageFromInput != null) {
            NotificationHelper.showNotification(
                context = context,
                title = "Meal Reminder",
                message = messageFromInput,
                notificationId = 1002
            )
            return Result.success()
        }

        // Logic for breakfast/lunch/dinner reminders based on time if no message passed
        // This is usually triggered by specific unique work names from SettingsViewModel
        
        return Result.success()
    }
}
