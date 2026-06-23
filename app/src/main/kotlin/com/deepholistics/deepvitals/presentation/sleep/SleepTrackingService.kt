package com.deepholistics.deepvitals.presentation.sleep

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.deepholistics.deepvitals.R
import com.deepholistics.deepvitals.domain.repository.HealthRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SleepTrackingService : Service() {

    @Inject
    lateinit var healthRepository: HealthRepository
    
    @Inject
    lateinit var preferencesManager: com.deepholistics.deepvitals.data.local.preferences.PreferencesManager

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = NotificationCompat.Builder(this, "sleep_tracking_channel")
            .setContentTitle("Sleep Tracking Active")
            .setContentText("Monitoring your rest session...")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()

        startForeground(2, notification)

        // Stale session check
        serviceScope.launch {
            val startTs = preferencesManager.sleepStartTimestamp.firstOrNull() ?: 0L
            if (startTs > 0) {
                val activeHours = (System.currentTimeMillis() - startTs) / (1000f * 60 * 60)
                if (activeHours > 16) {
                    healthRepository.endSleep(System.currentTimeMillis())
                    stopSelf()
                }
            }
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                "sleep_tracking_channel",
                "Sleep Tracking Channel",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.launch {
            // Optional: ensure state is consistent on unexpected kill
        }
    }
}
