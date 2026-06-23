package com.deepholistics.deepvitals.presentation.activity

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.deepholistics.deepvitals.R
import com.deepholistics.deepvitals.data.local.dao.ActivityDao
import com.deepholistics.deepvitals.data.local.entity.ActivityEntity
import com.deepholistics.deepvitals.domain.repository.ActivityRepository
import com.deepholistics.deepvitals.domain.repository.AuthRepository
import com.deepholistics.deepvitals.domain.repository.HealthRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class StepTrackingService : Service(), SensorEventListener, LocationListener {

    @Inject lateinit var activityDao: ActivityDao
    @Inject lateinit var activityRepository: ActivityRepository
    @Inject lateinit var authRepository: AuthRepository
    @Inject lateinit var healthRepository: HealthRepository
    @Inject lateinit var preferencesManager: com.deepholistics.deepvitals.data.local.preferences.PreferencesManager

    private var sensorManager: SensorManager? = null
    private var locationManager: LocationManager? = null
    private var stepCounterSensor: Sensor? = null
    private var accelerometerSensor: Sensor? = null

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val handler = Handler(Looper.getMainLooper())
    private val saveRunnable = object : Runnable {
        override fun run() {
            processMinuteStats()
            handler.postDelayed(this, 60000)
        }
    }

    private var baselineSteps = -1
    private var carryOverSteps = 0
    private var lastSensorValue = 0
    private var lastMinuteSensorValue = 0
    private var currentSteps = 0
    private var lastMinuteSteps = 0
    private var trackingDate = ""
    
    private var currentSpeedKmh = 0f
    private var continuousHighSpeedMins = 0
    private var continuousLowSpeedMins = 0
    private var isVehicleMode = false
    
    private var slowWalkSteps = 0
    private var normalWalkSteps = 0
    private var briskWalkSteps = 0
    private var runningSteps = 0
    private var activeMinutes = 0
    private var briskWalkMinutes = 0
    private var caloriesBurned = 0f
    private var sedentaryMinutes = 0

    private var userWeight = 70f
    private var userHeight = 170f
    private var userGender = ""
    
    private fun getCurrentDate() = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    override fun onCreate() {
        super.onCreate()
        Log.d("StepTrackingService", "Service onCreate started")
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        stepCounterSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        accelerometerSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (stepCounterSensor == null) {
            Log.e("StepTrackingService", "TYPE_STEP_COUNTER sensor NOT FOUND")
        } else {
            Log.d("StepTrackingService", "TYPE_STEP_COUNTER sensor found")
        }

        serviceScope.launch {
            preferencesManager.userWeight.collect { weight -> userWeight = weight }
        }
        serviceScope.launch {
            preferencesManager.userHeight.collect { height -> userHeight = height }
        }
        serviceScope.launch {
            preferencesManager.userGender.collect { gender -> userGender = gender }
        }

        serviceScope.launch {
            val today = getCurrentDate()
            trackingDate = today
            activityDao.getActivityByDate(today).firstOrNull()?.let {
                currentSteps = it.totalSteps
                lastMinuteSteps = currentSteps
                
                slowWalkSteps = it.slowWalkSteps
                normalWalkSteps = it.normalWalkSteps
                briskWalkSteps = it.briskWalkSteps
                runningSteps = it.runningSteps
                activeMinutes = it.activeMinutes
                briskWalkMinutes = it.briskWalkMinutes
                caloriesBurned = it.caloriesBurned
                sedentaryMinutes = it.sedentaryMinutes
                
                // Restore tracking state
                baselineSteps = it.baselineSteps
                carryOverSteps = it.carryOverSteps
                lastSensorValue = it.lastSensorValue
                lastMinuteSensorValue = lastSensorValue
            }
            
            // If baseline is still -1 after DB load, use DataStore as fallback
            if (baselineSteps == -1) {
                val savedBaselineDate = preferencesManager.stepBaselineDate.firstOrNull() ?: ""
                if (savedBaselineDate == today) {
                    baselineSteps = preferencesManager.stepBaseline.firstOrNull() ?: -1
                    carryOverSteps = preferencesManager.stepCarryOver.firstOrNull() ?: 0
                }
            }
            
            withContext(Dispatchers.Main) {
                registerSensors()
                handler.postDelayed(saveRunnable, 60000)
            }
        }
    }

    private fun registerSensors() {
        Log.d("StepTrackingService", "Registering sensors")
        sensorManager?.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_NORMAL)
        sensorManager?.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_NORMAL)
        
        if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            Log.d("StepTrackingService", "Requesting location updates")
            locationManager?.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 10000L, 10f, this)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("StepTrackingService", "onStartCommand - re-registering sensors")
        registerSensors()
        
        createNotificationChannel()
        val notification = NotificationCompat.Builder(this, "step_tracking_channel")
            .setContentTitle("DeepVitals AI Activity")
            .setContentText("Actively monitoring your health metrics")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
        } else {
            startForeground(1, notification)
        }

        return START_STICKY
    }

    private fun processMinuteStats() {
        val today = getCurrentDate()
        if (today != trackingDate) {
            handleDateRollover(today)
            return
        }

        // Vehicle Detection State Machine
        if (currentSpeedKmh > 20f) {
            continuousHighSpeedMins++
            continuousLowSpeedMins = 0
            if (continuousHighSpeedMins >= 5) isVehicleMode = true
        } else {
            continuousHighSpeedMins = 0
            if (isVehicleMode) {
                continuousLowSpeedMins++
                if (continuousLowSpeedMins >= 2) isVehicleMode = false
            }
        }

        val sensorValue = lastSensorValue
        val cadence = sensorValue - lastMinuteSensorValue
        lastMinuteSensorValue = sensorValue

        if (isVehicleMode) {
            // Vehicle mode: Don't count anything
            // Steps are already ignored in onSensorChanged by moving baseline
        } else {
            if (cadence >= 20) {
                activeMinutes++
                val met: Float
                when {
                    cadence < 60 -> {
                        normalWalkSteps = (normalWalkSteps - cadence).coerceAtLeast(0)
                        slowWalkSteps += cadence
                        met = 2.8f
                    }
                    cadence < 100 -> {
                        met = 3.5f
                    }
                    cadence < 130 -> {
                        normalWalkSteps = (normalWalkSteps - cadence).coerceAtLeast(0)
                        briskWalkSteps += cadence
                        briskWalkMinutes++
                        met = 4.5f
                    }
                    else -> {
                        normalWalkSteps = (normalWalkSteps - cadence).coerceAtLeast(0)
                        runningSteps += cadence
                        met = 8.0f
                    }
                }
                caloriesBurned += met * userWeight * (1f / 60f)
            } else {
                // Sedentary (cadence < 20)
                if (cadence > 0) {
                    normalWalkSteps = (normalWalkSteps - cadence).coerceAtLeast(0)
                    slowWalkSteps += cadence
                }
                
                val calendar = Calendar.getInstance()
                val elapsedMins = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
                if (sedentaryMinutes < elapsedMins) {
                    sedentaryMinutes++
                }
            }
        }

        currentSteps = slowWalkSteps + normalWalkSteps + briskWalkSteps + runningSteps
        lastMinuteSteps = currentSteps

        saveToDb()
        
        // Detailed Tracking Report Log
        val stepLength = calculateStepLength()
        val distanceKm = (currentSteps * stepLength) / 1000f
        val activeHours = activeMinutes / 60f
        val avgSpeed = if (activeHours > 0) distanceKm / activeHours else 0f
        
        Log.d("StepTrackingAI", """
            TRACKING REPORT
            Date=$trackingDate
            Sensor=$sensorValue
            Baseline=$baselineSteps
            CarryOver=$carryOverSteps
            DailySteps=$currentSteps
            Slow=$slowWalkSteps
            Normal=$normalWalkSteps
            Brisk=$briskWalkSteps
            Running=$runningSteps
            Distance=${"%.2f".format(distanceKm)}km
            Calories=${caloriesBurned.toInt()}
            Speed=${"%.1f".format(avgSpeed)}km/h
            Sedentary=${sedentaryMinutes}min
            VehicleMode=$isVehicleMode
        """.trimIndent())

        serviceScope.launch {
            healthRepository.checkGoalCompletion("steps", currentSteps.toFloat())
        }
    }

    private fun handleDateRollover(newDate: String) {
        Log.d("StepTrackingService", "Date rollover: $trackingDate -> $newDate")
        
        saveToDb()
        
        serviceScope.launch {
            activityRepository.archiveActivityBefore(newDate)
        }

        currentSteps = 0
        lastMinuteSteps = 0
        slowWalkSteps = 0
        normalWalkSteps = 0
        briskWalkSteps = 0
        runningSteps = 0
        activeMinutes = 0
        briskWalkMinutes = 0
        caloriesBurned = 0f
        sedentaryMinutes = 0
        continuousHighSpeedMins = 0
        continuousLowSpeedMins = 0
        isVehicleMode = false
        
        baselineSteps = lastSensorValue
        lastMinuteSensorValue = lastSensorValue
        carryOverSteps = 0
        trackingDate = newDate
        
        serviceScope.launch {
            preferencesManager.setStepBaseline(baselineSteps, newDate)
            preferencesManager.setStepCarryOver(0)
        }
        
        saveToDb()
    }

    private fun calculateStepLength(): Float {
        return when (userGender.lowercase()) {
            "male" -> userHeight * 0.415f / 100f
            "female" -> userHeight * 0.413f / 100f
            else -> 0.762f
        }
    }

    private fun saveToDb() {
        val stepLength = calculateStepLength()
        val distanceKm = (currentSteps * stepLength) / 1000f
        val activeHours = activeMinutes / 60f
        val avgSpeed = if (activeHours > 0) distanceKm / activeHours else 0f

        val entity = ActivityEntity(
            date = trackingDate.ifBlank { getCurrentDate() },
            totalSteps = currentSteps,
            slowWalkSteps = slowWalkSteps,
            normalWalkSteps = normalWalkSteps,
            briskWalkSteps = briskWalkSteps,
            runningSteps = runningSteps,
            distanceMeters = distanceKm * 1000f,
            activeMinutes = activeMinutes,
            briskWalkMinutes = briskWalkMinutes,
            caloriesBurned = caloriesBurned,
            averageSpeedKmh = avgSpeed,
            sedentaryMinutes = sedentaryMinutes,
            userWeightKg = userWeight,
            userHeightCm = userHeight,
            baselineSteps = baselineSteps,
            carryOverSteps = carryOverSteps,
            lastSensorValue = lastSensorValue,
            timestamp = System.currentTimeMillis()
        )

        serviceScope.launch {
            activityDao.insertActivity(entity)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_STEP_COUNTER) {
            val sensorValue = event.values[0].toInt()
            
            val today = getCurrentDate()
            if (today != trackingDate && trackingDate.isNotEmpty()) {
                lastSensorValue = sensorValue
                handleDateRollover(today)
                return
            }
            
            if (baselineSteps == -1) {
                baselineSteps = sensorValue
                trackingDate = today
                lastMinuteSensorValue = sensorValue
                serviceScope.launch {
                    preferencesManager.setStepBaseline(baselineSteps, today)
                }
            }

            if (sensorValue < lastSensorValue) {
                // Phone rebooted
                carryOverSteps += (lastSensorValue - baselineSteps)
                baselineSteps = sensorValue
                serviceScope.launch {
                    preferencesManager.setStepBaseline(baselineSteps, today)
                    preferencesManager.setStepCarryOver(carryOverSteps)
                }
            }
            
            if (isVehicleMode) {
                val delta = sensorValue - lastSensorValue
                if (delta > 0) {
                    baselineSteps += delta
                }
            }
            
            lastSensorValue = sensorValue
            
            val absoluteTotal = (sensorValue - baselineSteps) + carryOverSteps
            val currentSum = slowWalkSteps + normalWalkSteps + briskWalkSteps + runningSteps
            val delta = absoluteTotal - currentSum
            
            if (delta > 0 && !isVehicleMode) {
                normalWalkSteps += delta
            }
            
            currentSteps = slowWalkSteps + normalWalkSteps + briskWalkSteps + runningSteps
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onLocationChanged(location: Location) {
        currentSpeedKmh = location.speed * 3.6f // m/s to km/h
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                "step_tracking_channel",
                "Step Tracking Channel",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        Log.d("StepTrackingService", "Service onDestroy")
        sensorManager?.unregisterListener(this)
        handler.removeCallbacks(saveRunnable)
        serviceScope.cancel()
    }
}
