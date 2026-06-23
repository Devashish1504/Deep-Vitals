package com.deepholistics.deepvitals.utils

import android.content.Context
import com.deepholistics.deepvitals.data.local.dao.NotificationDao
import com.deepholistics.deepvitals.data.local.entity.NotificationEntity
import com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InternalNotificationManager @Inject constructor(
    private val notificationDao: NotificationDao,
    private val preferencesManager: PreferencesManager
) {
    /**
     * Sends a reminder notification only if Rule 2 (Frequency) is met.
     */
    suspend fun sendReminder(context: Context, title: String, message: String, id: Int, type: String) {
        val lastSent = preferencesManager.lastReminderTimestamp.firstOrNull() ?: 0L
        val now = System.currentTimeMillis()
        
        // Rule 2: Motivational reminders max once every 2 hours
        if (now - lastSent >= 2 * 60 * 60 * 1000L) {
            NotificationHelper.showNotification(context, title, message, id)
            notificationDao.insertNotification(NotificationEntity(title = title, message = message, type = type))
            preferencesManager.setLastReminderTimestamp(now)
        }
    }

    /**
     * Sends an immediate notification (e.g. goal reached) and saves to history.
     */
    suspend fun sendImmediate(context: Context, title: String, message: String, id: Int, type: String) {
        NotificationHelper.showNotification(context, title, message, id)
        notificationDao.insertNotification(NotificationEntity(title = title, message = message, type = type))
    }
}
