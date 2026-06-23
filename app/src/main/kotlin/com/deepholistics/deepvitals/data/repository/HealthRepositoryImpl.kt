package com.deepholistics.deepvitals.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.deepholistics.deepvitals.data.remote.api.AIMessageDto
import com.deepholistics.deepvitals.data.remote.api.AIRequest
import com.deepholistics.deepvitals.data.remote.api.DeepVitalsApi
import com.deepholistics.deepvitals.domain.model.*
import com.deepholistics.deepvitals.domain.repository.*
import androidx.room.Transaction
import com.deepholistics.deepvitals.utils.MockDataProvider
import com.deepholistics.deepvitals.workers.SleepReminderWorker
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import com.deepholistics.deepvitals.data.local.dao.*
import com.deepholistics.deepvitals.data.local.entity.*
import com.deepholistics.deepvitals.utils.NotificationHelper
import com.deepholistics.deepvitals.utils.ReportProcessorUtil
import com.deepholistics.deepvitals.utils.VectorSearchHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

// Mappers
fun BiomarkerEntity.toDomain() = BiomarkerData(
    id = id,
    name = name,
    value = value,
    unit = unit,
    normalMin = normalMin,
    normalMax = normalMax,
    category = category,
    testType = try { BiomarkerTestType.valueOf(testType) } catch (e: Exception) { BiomarkerTestType.BLOOD },
    recommendation = recommendation,
    lastUpdated = lastUpdated
)

fun BiomarkerData.toEntity() = BiomarkerEntity(
    id = id,
    name = name,
    value = value,
    unit = unit,
    normalMin = normalMin,
    normalMax = normalMax,
    category = category,
    testType = testType.name,
    recommendation = recommendation,
    lastUpdated = lastUpdated
)

fun StreakEntity.toDomain() = Streaks(
    hydrationStreak = hydrationStreak,
    stepsStreak = stepsStreak,
    calorieStreak = calorieStreak,
    healthStreak = healthStreak,
    todayHydrationGoalAchieved = todayHydrationGoalAchieved,
    todayStepsGoalAchieved = todayStepsGoalAchieved,
    todayCalorieGoalAchieved = todayCalorieGoalAchieved,
    todayHealthGoalAchieved = todayHealthGoalAchieved
)

fun WellnessReportEntity.toDomain() = WellnessReport(
    summary = summary,
    focusAreas = if (focusAreas.isBlank()) emptyList() else focusAreas.split(","),
    weekScore = weekScore,
    lastUpdated = lastUpdated
)

@Singleton
class HealthRepositoryImpl @Inject constructor(
    private val context: Context,
    private val api: DeepVitalsApi,
    @Named("anthropic_api_key") private val apiKey: String,
    private val reportChunkDao: ReportChunkDao,
    private val biomarkerDao: BiomarkerDao,
    private val sleepDao: SleepDao,
    private val historicalSleepDao: HistoricalSleepDao,
    private val streakDao: StreakDao,
    private val historicalActivityDao: HistoricalActivityDao,
    private val activityRepository: ActivityRepository,
    private val nutritionRepository: NutritionRepository,
    private val hydrationRepository: HydrationRepository,
    private val preferencesManager: com.deepholistics.deepvitals.data.local.preferences.PreferencesManager,
    private val authRepository: AuthRepository,
    private val notificationManager: com.deepholistics.deepvitals.utils.InternalNotificationManager,
    private val hydrationHistoryDao: HydrationHistoryDao,
    private val wellnessReportDao: WellnessReportDao
) : HealthRepository {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    override fun getTodayHealthScore(): Flow<HealthScore?> {
        return combine(
            getBiomarkers(),
            activityRepository.getTodayActivity(),
            hydrationRepository.getTodayIntake(),
            getSleepForHealthScore(),
            nutritionRepository.getTodayEntries(),
            preferencesManager.stepsTarget,
            preferencesManager.waterTarget,
            preferencesManager.sleepTarget,
            preferencesManager.calorieTarget
        ) { args ->
            val biomarkers = args[0] as List<BiomarkerData>
            val activity = args[1] as? ActivityData
            val hydrationMl = args[2] as Int
            val sleep = args[3] as? SleepData
            val nutritionEntries = args[4] as List<NutritionEntry>
            val stepsTarget = args[5] as Int
            val waterTarget = args[6] as Int
            val sleepTarget = args[7] as Float
            val calorieTarget = args[8] as Int

            val bScore = if (biomarkers.isEmpty()) 0 else {
                biomarkers.map {
                    when (it.status) {
                        BiomarkerStatus.NORMAL -> 100
                        BiomarkerStatus.LOW, BiomarkerStatus.HIGH -> 75
                        else -> 50
                    }
                }.average().toInt()
            }

            val aScore = if (stepsTarget > 0) {
                ((activity?.totalSteps ?: 0).toFloat() / stepsTarget * 100).coerceAtMost(100f).toInt()
            } else 0

            val todayCals = nutritionEntries.sumOf { it.calories }
            val calAdherence = if (calorieTarget > 0) {
                val diff = Math.abs(todayCals - calorieTarget)
                (100 - (diff.toFloat() / calorieTarget * 100)).coerceIn(0f, 100f)
            } else 0f
            
            var recBonus = 0f
            val deficientMarkers = biomarkers.filter { it.status != BiomarkerStatus.NORMAL }.map { it.name.lowercase() }
            if (deficientMarkers.isNotEmpty()) {
                val complianceCount = nutritionEntries.count { entry ->
                    val food = entry.foodName.lowercase()
                    (deficientMarkers.contains("vitamin d") && (food.contains("egg") || food.contains("fish") || food.contains("mushroom"))) ||
                    (deficientMarkers.contains("iron") && (food.contains("spinach") || food.contains("meat") || food.contains("lentil"))) ||
                    (deficientMarkers.contains("b12") && (food.contains("milk") || food.contains("curd") || food.contains("meat")))
                }
                recBonus = (complianceCount.toFloat() / deficientMarkers.size * 30).coerceAtMost(30f)
            }
            val nScore = (calAdherence * 0.7f + recBonus).toInt().coerceAtMost(100)

            val hScore = if (waterTarget > 0) {
                (hydrationMl.toFloat() / waterTarget * 100).coerceAtMost(100f).toInt()
            } else 0

            val sleepTargetScore = 8.0f
            val sScore = ((sleep?.durationHours ?: 0f) / sleepTargetScore * 100).coerceAtMost(100f).toInt()

            val overall = (bScore * 0.4f + aScore * 0.2f + nScore * 0.15f + hScore * 0.1f + sScore * 0.15f).toInt()

            HealthScore(
                overallScore = overall,
                biomarkerScore = bScore,
                movementScore = aScore,
                hydrationScore = hScore,
                nutritionScore = nScore,
                sleepScore = sScore
            )
        }
    }

    private fun getSleepForHealthScore(): Flow<SleepData?> {
        val todayStr = dateFormat.format(Date())
        val yesterdayStr = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.let { dateFormat.format(it.time) }
        
        return combine(
            sleepDao.getSleepByDate(yesterdayStr),
            sleepDao.getSleepByDate(todayStr)
        ) { yesterdaySleep, todaySleep ->
            // Try yesterday's date first because that is where last night's sleep is stored
            val yesterdayDur = if (yesterdaySleep != null && yesterdaySleep.endTime > 0) yesterdaySleep.durationHours else 0f
            val todayDur = if (todaySleep != null && todaySleep.endTime > 0) todaySleep.durationHours else 0f
            
            val target = when {
                yesterdayDur > 0 -> yesterdaySleep
                todayDur > 0 -> todaySleep
                else -> null
            }

            target?.let {
                SleepData(
                    durationHours = if (it.endTime > 0) it.durationHours else 0f,
                    quality = it.qualityScore,
                    date = it.timestamp
                )
            }
        }
    }

    override fun getSleepForDisplay(): Flow<SleepData?> {
        val todayStr = dateFormat.format(Date())
        val yesterdayStr = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.let { dateFormat.format(it.time) }
        
        val ticker = flow {
            while (true) {
                emit(System.currentTimeMillis())
                delay(60000)
            }
        }

        return combine(
            sleepDao.getActiveSessionFlow(),
            sleepDao.getSleepByDate(yesterdayStr),
            sleepDao.getSleepByDate(todayStr),
            ticker
        ) { active, yesterday, today, currentTime ->
            val target = when {
                active != null -> active
                yesterday != null && yesterday.endTime > 0 -> yesterday
                today != null && today.endTime > 0 -> today
                else -> null
            }

            target?.let {
                val isLive = it.endTime == 0L
                val dur = if (isLive) (currentTime - it.startTime) / (1000f * 60 * 60) else it.durationHours
                SleepData(
                    durationHours = dur,
                    quality = if (isLive) calculateSleepQuality(dur) else it.qualityScore,
                    bedTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it.startTime)),
                    wakeTime = if (!isLive) SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it.endTime)) else "--:--",
                    date = it.timestamp
                )
            }
        }
    }

    override fun getMostRecentCompletedSleep(): Flow<SleepData?> {
        return historicalSleepDao.getLast7Days().map { list ->
            list.firstOrNull { it.durationHours in 1.0f..14.0f }?.let {
                SleepData(
                    durationHours = it.durationHours,
                    quality = it.qualityScore,
                    bedTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it.startTime)),
                    wakeTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it.endTime)),
                    date = it.timestamp
                )
            }
        }
    }

    override fun getWeeklyScores(): Flow<List<HealthScore>> = flow {
        emit((0..6).map { MockDataProvider.generateHealthScore() })
    }

    override fun getTodaySleep(): Flow<SleepData?> {
        val today = dateFormat.format(Date())
        val ticker = flow {
            while (true) {
                emit(System.currentTimeMillis())
                delay(60000) // Update every minute
            }
        }

        return combine(
            sleepDao.getSleepByDate(today),
            sleepDao.getActiveSessionFlow(),
            ticker
        ) { todaySleep, activeSleep, currentTime ->
            val target = activeSleep ?: todaySleep
            target?.let {
                val isLive = it.endTime == 0L
                val duration = if (!isLive) {
                    it.durationHours
                } else {
                    (currentTime - it.startTime) / (1000f * 60 * 60)
                }
                
                SleepData(
                    durationHours = duration,
                    quality = if (isLive) calculateSleepQuality(duration) else it.qualityScore,
                    bedTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it.startTime)),
                    wakeTime = if (!isLive) SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it.endTime)) else "--:--",
                    date = it.timestamp
                )
            }
        }
    }

    override fun getWeeklySleep(): Flow<List<SleepData>> {
        return sleepDao.getRecentSleep().map { entities ->
            entities.map {
                SleepData(
                    durationHours = it.durationHours,
                    quality = it.qualityScore,
                    bedTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it.startTime)),
                    wakeTime = if (it.endTime > 0) SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it.endTime)) else "--:--",
                    date = it.timestamp
                )
            }
        }
    }

    override fun getCurrentWeekSleep(): Flow<List<SleepData>> {
        val calendar = Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val startStr = dateFormat.format(calendar.time)
        return historicalSleepDao.getSleepAfter(startStr).map { list ->
            list.map {
                SleepData(
                    durationHours = it.durationHours,
                    quality = it.qualityScore,
                    bedTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it.startTime)),
                    wakeTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it.endTime)),
                    date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(it.date)?.time ?: it.timestamp
                )
            }
        }
    }

    override fun getSleepConsistency(): Flow<String> {
        return sleepDao.getRecentSleep().map { entities ->
            if (entities.size < 2) return@map "Not enough data"
            val startTimes = entities.map { it.startTime % (24 * 60 * 60 * 1000) }
            val avg = startTimes.average()
            val varianceMins = startTimes.map { Math.abs(it - avg) }.average() / (60 * 1000)
            when {
                varianceMins < 30 -> "High Consistency"
                varianceMins < 60 -> "Medium Consistency"
                else -> "Low Consistency"
            }
        }
    }

    override fun getAverageBedtime(): Flow<Long?> {
        return sleepDao.getRecentSleep().map { entities ->
            if (entities.isEmpty()) return@map null
            entities.map { it.startTime % (24 * 60 * 60 * 1000) }.average().toLong()
        }
    }

    override suspend fun startSleep(timestamp: Long) {
        withContext(Dispatchers.IO) {
            // Check for stale session (> 16h)
            sleepDao.getActiveSession()?.let { active ->
                val activeHours = (System.currentTimeMillis() - active.startTime) / (1000f * 60 * 60)
                if (activeHours > 16) {
                    // Force end stale session without archiving (it's invalid)
                    sleepDao.updateSleep(active.copy(endTime = -1)) // Mark as invalid/stale
                }
            }

            val sleepDate = dateFormat.format(Date(timestamp))
            val existing = sleepDao.getSleepByDate(sleepDate).firstOrNull()
            if (existing == null || existing.endTime != 0L) {
                sleepDao.insertSleep(SleepEntity(date = sleepDate, startTime = timestamp, timestamp = timestamp))
                preferencesManager.setSleepSessionActive(true)
                preferencesManager.setSleepStartTimestamp(timestamp)
            }
        }
    }

    override suspend fun endSleep(timestamp: Long) {
        withContext(Dispatchers.IO) {
            sleepDao.getActiveSession()?.let { active ->
                val durationHours = (timestamp - active.startTime) / (1000f * 60 * 60)
                
                // Only save/archive if duration is reasonable (1-14h)
                if (durationHours in 1.0f..14.0f) {
                    val updated = active.copy(
                        endTime = timestamp, 
                        durationHours = durationHours, 
                        qualityScore = calculateSleepQuality(durationHours)
                    )
                    sleepDao.updateSleep(updated)
                    
                    historicalSleepDao.insertHistorical(HistoricalSleepEntity(
                        date = updated.date,
                        startTime = updated.startTime,
                        endTime = updated.endTime,
                        durationHours = updated.durationHours,
                        qualityScore = updated.qualityScore,
                        timestamp = updated.timestamp
                    ))
                } else {
                    // Reject stuck/fake session
                    sleepDao.updateSleep(active.copy(endTime = -1))
                }
            }
            preferencesManager.setSleepSessionActive(false)
            preferencesManager.setSleepStartTimestamp(0L)
            scheduleSleepReminder()
        }
    }

    override suspend fun addManualSleep(startTime: Long, endTime: Long, date: String) {
        withContext(Dispatchers.IO) {
            val durationMs = if (endTime > startTime) endTime - startTime else (endTime + 24 * 60 * 60 * 1000) - startTime
            val durationHours = durationMs / (1000f * 60 * 60)
            val quality = calculateSleepQuality(durationHours)
            val entity = SleepEntity(date = date, startTime = startTime, endTime = endTime, durationHours = durationHours, qualityScore = quality, timestamp = System.currentTimeMillis())
            sleepDao.insertSleep(entity)
            historicalSleepDao.insertHistorical(HistoricalSleepEntity(date = entity.date, startTime = entity.startTime, endTime = entity.endTime, durationHours = entity.durationHours, qualityScore = entity.qualityScore, timestamp = entity.timestamp))
        }
    }

    private fun calculateSleepQuality(hours: Float): Int = when { hours < 4 -> 2; hours < 6 -> 5; hours < 8 -> 8; hours <= 9 -> 10; else -> 6 }

    @Transaction
    override suspend fun deleteTodaySleep() {
        withContext(Dispatchers.IO) {
            sleepDao.getAllSleepSync().forEach { data ->
                if (data.durationHours > 0) historicalSleepDao.insertHistorical(HistoricalSleepEntity(date = data.date, startTime = data.startTime, endTime = data.endTime, durationHours = data.durationHours, qualityScore = data.qualityScore, timestamp = data.timestamp))
            }
            sleepDao.deleteAll()
        }
    }

    override suspend fun scheduleSleepReminder() {
        val avgBedtime = getAverageBedtime().firstOrNull() ?: return
        val currentTime = Calendar.getInstance().timeInMillis % (24 * 60 * 60 * 1000)
        var delay = avgBedtime - currentTime - TimeUnit.MINUTES.toMillis(30)
        if (delay < 0) delay += TimeUnit.DAYS.toMillis(1)
        val reminderRequest = OneTimeWorkRequestBuilder<SleepReminderWorker>().setInitialDelay(delay, TimeUnit.MILLISECONDS).build()
        WorkManager.getInstance(context).enqueue(reminderRequest)
    }

    override fun getStreaks(): Flow<Streaks?> = streakDao.getStreaks().map { it?.toDomain() }

    override suspend fun checkGoalCompletion(type: String, currentProgress: Float) = withContext(Dispatchers.IO) {
        val streaks = streakDao.getStreaks().firstOrNull() ?: StreakEntity()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val isNotificationsEnabled = preferencesManager.isNotificationsEnabled.firstOrNull() ?: true
        val target = when (type) {
            "hydration" -> preferencesManager.waterTarget.firstOrNull()?.toFloat() ?: 2000f
            "steps" -> preferencesManager.stepsTarget.firstOrNull()?.toFloat() ?: 10000f
            "nutrition" -> preferencesManager.calorieTarget.firstOrNull()?.toFloat() ?: 2000f
            "health" -> 80f
            else -> 0f
        }
        val isMet = when (type) {
            "hydration", "steps" -> currentProgress >= target
            "nutrition" -> currentProgress >= target * 0.9f && currentProgress <= target * 1.1f
            "health" -> currentProgress > target
            else -> false
        }
        if (isMet) {
            val alreadyMet = when(type) { "hydration" -> streaks.todayHydrationGoalAchieved; "steps" -> streaks.todayStepsGoalAchieved; "nutrition" -> streaks.todayCalorieGoalAchieved; "health" -> streaks.todayHealthGoalAchieved; else -> true }
            if (!alreadyMet) {
                val updatedStreaks = when(type) {
                    "hydration" -> streaks.copy(hydrationStreak = streaks.hydrationStreak + 1, todayHydrationGoalAchieved = true, lastUpdatedDate = todayStr)
                    "steps" -> streaks.copy(stepsStreak = streaks.stepsStreak + 1, todayStepsGoalAchieved = true, lastUpdatedDate = todayStr)
                    "nutrition" -> streaks.copy(calorieStreak = streaks.calorieStreak + 1, todayCalorieGoalAchieved = true, lastUpdatedDate = todayStr)
                    "health" -> streaks.copy(healthStreak = streaks.healthStreak + 1, todayHealthGoalAchieved = true, lastUpdatedDate = todayStr)
                    else -> streaks
                }
                streakDao.insertStreak(updatedStreaks)
                val alreadyNotified = when (type) { "hydration" -> preferencesManager.hydrationGoalNotified.firstOrNull() ?: false; "steps" -> preferencesManager.stepsGoalNotified.firstOrNull() ?: false; else -> true }
                if (!alreadyNotified && isNotificationsEnabled) {
                    val (title, message) = when (type) {
                        "hydration" -> "Hydration Goal Crushed!" to "Amazing! You have drunk ${target.toInt()}ml today."
                        "steps" -> "Steps Goal Done!" to "You are absolutely killing it today!"
                        "health" -> "Health Champion!" to "Your Health Score is above 80!"
                        else -> "" to ""
                    }
                    if (title.isNotEmpty()) {
                        notificationManager.sendImmediate(context, title, message, 2000 + type.hashCode(), type.uppercase())
                        if (type == "hydration") preferencesManager.setHydrationGoalNotified(true) else if (type == "steps") preferencesManager.setStepsGoalNotified(true)
                    }
                }
            }
        } else {
            val alreadyMet = when(type) { "hydration" -> streaks.todayHydrationGoalAchieved; "steps" -> streaks.todayStepsGoalAchieved; "nutrition" -> streaks.todayCalorieGoalAchieved; "health" -> streaks.todayHealthGoalAchieved; else -> false }
            if (alreadyMet) {
                val updatedStreaks = when(type) {
                    "hydration" -> streaks.copy(hydrationStreak = (streaks.hydrationStreak - 1).coerceAtLeast(0), todayHydrationGoalAchieved = false, lastUpdatedDate = todayStr)
                    "steps" -> streaks.copy(stepsStreak = (streaks.stepsStreak - 1).coerceAtLeast(0), todayStepsGoalAchieved = false, lastUpdatedDate = todayStr)
                    "nutrition" -> streaks.copy(calorieStreak = (streaks.calorieStreak - 1).coerceAtLeast(0), todayCalorieGoalAchieved = false, lastUpdatedDate = todayStr)
                    "health" -> streaks.copy(healthStreak = (streaks.healthStreak - 1).coerceAtLeast(0), todayHealthGoalAchieved = false, lastUpdatedDate = todayStr)
                    else -> streaks
                }
                streakDao.insertStreak(updatedStreaks)
            }
        }
    }

    override fun getWellnessInsights(): Flow<List<WellnessInsight>> = flow { emit(MockDataProvider.generateWellnessInsights()) }
    override fun getWellnessReport(): Flow<WellnessReport?> = wellnessReportDao.getLatestReport().map { it?.toDomain() }

    override suspend fun generateWeeklyWellnessReport(): Result<Unit> = withContext(Dispatchers.IO) {
        val effectiveApiKey = apiKey.ifBlank { "" }
        return@withContext try {
            val stepsList = historicalActivityDao.getLast7Days().firstOrNull() ?: emptyList()
            val waterList = hydrationHistoryDao.getLast30Days().map { it.take(7) }.firstOrNull() ?: emptyList()
            val sleepList = historicalSleepDao.getLast7Days().firstOrNull() ?: emptyList()
            
            val stepsTarget = preferencesManager.stepsTarget.firstOrNull() ?: 10000
            val waterTarget = preferencesManager.waterTarget.firstOrNull() ?: 2000
            val sleepTarget = preferencesManager.sleepTarget.firstOrNull() ?: 8f
            val calorieTarget = preferencesManager.calorieTarget.firstOrNull() ?: 2000

            val avgSteps = if (stepsList.isNotEmpty()) stepsList.map { it.totalSteps }.average().toInt() else 0
            val stepGoalDays = stepsList.count { it.totalSteps >= stepsTarget }
            val avgWater = if (waterList.isNotEmpty()) waterList.map { it.totalAmountMl }.average().toInt() else 0
            val hydrationGoalDays = waterList.count { it.totalAmountMl >= waterTarget }
            val avgSleep = if (sleepList.isNotEmpty()) sleepList.map { it.durationHours }.average().toFloat() else 0f
            val avgCalories = if (stepsList.isNotEmpty()) stepsList.map { it.caloriesBurned }.average().toInt() else 0 

            val prompt = """
                Generate a weekly wellness report based on this data:
                Average steps: $avgSteps (goal: $stepsTarget)
                Days step goal achieved: $stepGoalDays/7
                Average water: ${avgWater}ml (goal: ${waterTarget}ml)
                Days hydration goal achieved: $hydrationGoalDays/7
                Average sleep: $avgSleep hours (goal: $sleepTarget)
                Average calories: $avgCalories kcal (goal: $calorieTarget)

                Write a 3-4 sentence weekly summary.
                Identify 2-3 focus areas for next week.
                Be specific with the numbers.
                Be encouraging and friendly.
                Return ONLY JSON:
                {
                  "summary": "...",
                  "focusAreas": ["area1", "area2", "area3"],
                  "weekScore": 83
                }
            """.trimIndent()

            val request = AIRequest(
                model = "claude-sonnet-4-6",
                max_tokens = 2048,
                messages = listOf(AIMessageDto(role = "user", content = com.deepholistics.deepvitals.data.remote.api.textContent(prompt)))
            )
            val response = api.sendMessage(apiKey = effectiveApiKey, request = request)
            val rawText = response.getText().trim()
            val cleanJson = rawText
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            
            val obj = JSONObject(cleanJson)
            
            val focusAreasArr = obj.getJSONArray("focusAreas")
            val focusAreasList = mutableListOf<String>()
            for (i in 0 until focusAreasArr.length()) focusAreasList.add(focusAreasArr.getString(i))
            
            wellnessReportDao.insertReport(WellnessReportEntity(
                summary = obj.getString("summary"),
                focusAreas = focusAreasList.joinToString(","),
                weekScore = obj.getInt("weekScore"),
                lastUpdated = System.currentTimeMillis()
            ))
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("WellnessReportAI", "Report generation failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    override fun getBiomarkers(): Flow<List<BiomarkerData>> = biomarkerDao.getAllBiomarkers().map { entities -> entities.map { it.toDomain() } }
    override suspend fun saveBiomarkers(biomarkers: List<BiomarkerData>): Result<Unit> = withContext(Dispatchers.IO) { try { if (biomarkers.isEmpty()) return@withContext Result.success(Unit); biomarkerDao.insertAll(biomarkers.map { it.toEntity() }); Result.success(Unit) } catch (e: Exception) { Result.failure(e) } }
    override suspend fun suggestHealthGoals(biomarkers: List<BiomarkerData>): Result<HealthGoalSuggestion> = withContext(Dispatchers.IO) {
        val effectiveApiKey = apiKey.ifBlank { "" }
        return@withContext try {
            val biomarkerText = biomarkers.joinToString("\n") { 
                "${it.name}: ${it.value} ${it.unit} (Normal: ${it.normalMin}-${it.normalMax}, Status: ${it.status.displayName})" 
            }
            
            val prompt = """
                You are a health advisor AI. Analyze these biomarker results and suggest personalized health goals for this user.

                Biomarkers:
                $biomarkerText

                Based on these results suggest:
                1. Daily water intake target in ml
                2. Daily steps target
                3. Daily sleep duration target in hours
                4. Daily calorie intake target in kcal
                5. Overall health goals (example: Lose Weight, Build Stamina, Improve Immunity, Maintain Health)
                6. Brief explanation for each suggestion based on the specific biomarker values

                If all biomarkers are normal and user is healthy, set standard WHO targets.
                Return ONLY JSON:
                {
                  "waterTargetMl": 2000,
                  "stepsTarget": 10000,
                  "sleepTargetHours": 8.0,
                  "calorieTarget": 2000,
                  "healthGoals": ["Maintain Good Health"],
                  "explanations": {
                    "water": "...", "steps": "...", "sleep": "...", "calories": "...", "goals": "..."
                  }
                }
            """.trimIndent()

            val request = AIRequest(
                model = "claude-sonnet-4-6", 
                max_tokens = 2048, 
                messages = listOf(AIMessageDto(role = "user", content = com.deepholistics.deepvitals.data.remote.api.textContent(prompt)))
            )
            val response = api.sendMessage(apiKey = effectiveApiKey, request = request)
            val rawText = response.getText().trim()
            val cleanJson = rawText.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val obj = JSONObject(cleanJson)
            val explanations = obj.getJSONObject("explanations")
            
            val goals = mutableListOf<String>()
            val goalsArray = obj.getJSONArray("healthGoals")
            for (i in 0 until goalsArray.length()) goals.add(goalsArray.getString(i))

            Result.success(HealthGoalSuggestion(
                waterTargetMl = obj.getInt("waterTargetMl"),
                stepsTarget = obj.getInt("stepsTarget"),
                sleepTargetHours = obj.getDouble("sleepTargetHours").toFloat(),
                calorieTarget = obj.getInt("calorieTarget"),
                healthGoals = goals,
                explanations = GoalExplanations(
                    water = explanations.getString("water"),
                    steps = explanations.getString("steps"),
                    sleep = explanations.getString("sleep"),
                    calories = explanations.getString("calories"),
                    goals = explanations.getString("goals")
                )
            ))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    override suspend fun deleteAllBiomarkers(): Result<Unit> = withContext(Dispatchers.IO) { try { biomarkerDao.deleteAll(); Result.success(Unit) } catch (e: Exception) { Result.failure(e) } }
    override suspend fun deleteAllData(): Result<Unit> = withContext(Dispatchers.IO) { try { biomarkerDao.deleteAll(); activityRepository.deleteAll(); nutritionRepository.deleteAll(); hydrationRepository.deleteAll(); sleepDao.deleteAll(); Result.success(Unit) } catch (e: Exception) { Result.failure(e) } }

    override suspend fun cleanupCorruptedSleep() {
        withContext(Dispatchers.IO) {
            sleepDao.getAllSleepSync().forEach { entity ->
                if (entity.durationHours > 14.0f) {
                    sleepDao.deleteSleep(entity)
                }
            }
        }
    }

    override suspend fun analyzeBiomarkerReport(base64Image: String): Result<List<BiomarkerData>> = withContext(Dispatchers.IO) {
        val effectiveApiKey = apiKey.ifBlank { "" }
        return@withContext try {
            val prompt = """
                You are a highly accurate Medical Report Analyst. Extract ALL biomarkers from this lab report image.
                Identify values, units, and normal ranges.
                Return ONLY a JSON array of objects:
                [{"name": "...", "value": 0.0, "unit": "...", "normalMin": 0.0, "normalMax": 0.0, "category": "...", "testType": "BLOOD", "recommendation": "..."}]
            """.trimIndent()
            
            val request = AIRequest(
                model = "claude-sonnet-4-6", 
                max_tokens = 2048, 
                messages = listOf(AIMessageDto(role = "user", content = com.deepholistics.deepvitals.data.remote.api.imageContent(base64Image, prompt)))
            )
            val response = api.sendMessage(apiKey = effectiveApiKey, request = request)
            val rawText = response.getText().trim()
            val cleanJson = rawText.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            Result.success(parseBiomarkerJson(cleanJson))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseBiomarkerJson(jsonText: String): List<BiomarkerData> {
        return try {
            val jsonStr = if (jsonText.contains("[")) jsonText.substring(jsonText.indexOf("["), jsonText.lastIndexOf("]") + 1) else "[]"
            val jsonArray = JSONArray(jsonStr)
            val results = mutableListOf<BiomarkerData>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                results.add(BiomarkerData(
                    name = obj.optString("name", "Unknown"),
                    value = obj.optDouble("value", 0.0).toFloat(),
                    unit = obj.optString("unit", ""),
                    normalMin = obj.optDouble("normalMin", 0.0).toFloat(),
                    normalMax = obj.optDouble("normalMax", 0.0).toFloat(),
                    category = obj.optString("category", "General"),
                    testType = try { BiomarkerTestType.valueOf(obj.optString("testType", "BLOOD")) } catch (e: Exception) { BiomarkerTestType.BLOOD },
                    recommendation = obj.optString("recommendation", "")
                ))
            }
            results
        } catch (e: Exception) { emptyList() }
    }
    override suspend fun analyzeBiomarkerPdf(context: Context, uri: Uri, onProgress: (Int, Int) -> Unit): Result<List<BiomarkerData>> = withContext(Dispatchers.IO) {
        val effectiveApiKey = apiKey.ifBlank { "" }
        val markerMap = mutableMapOf<String, BiomarkerData>()
        
        return@withContext try {
            val totalPages = ReportProcessorUtil.getPdfPageCount(context, uri)
            if (totalPages == 0) return@withContext Result.failure(Exception("Empty PDF or unreadable."))

            val batchSize = 3
            var currentPage = 1
            
            while (currentPage <= totalPages) {
                val endPage = minOf(currentPage + batchSize - 1, totalPages)
                onProgress(endPage, totalPages)
                
                try {
                    val batchText = ReportProcessorUtil.extractTextFromPdfRange(context, uri, currentPage, endPage)
                    if (batchText.isNotBlank()) {
                        val prompt = """
                            You are a highly accurate Medical Report Analyst. Extract ALL biomarkers from this medical report text.
                            Identify values, units, and normal ranges.
                            Return ONLY a JSON array of objects:
                            [{"name": "...", "value": 0.0, "unit": "...", "normalMin": 0.0, "normalMax": 0.0, "category": "...", "testType": "BLOOD", "recommendation": "..."}]
                            
                            TEXT CONTENT:
                            $batchText
                        """.trimIndent()
                        
                        val request = AIRequest(
                            model = "claude-sonnet-4-6", 
                            max_tokens = 2048, 
                            messages = listOf(AIMessageDto(role = "user", content = com.deepholistics.deepvitals.data.remote.api.textContent(prompt)))
                        )
                        val response = api.sendMessage(apiKey = effectiveApiKey, request = request)
                        val rawText = response.getText().trim()
                        val cleanJson = rawText.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
                        val extracted = parseBiomarkerJson(cleanJson)
                        extracted.forEach { marker ->
                            markerMap[marker.name.lowercase().trim()] = marker
                        }
                    }
                    System.gc()
                    delay(50)
                } catch (e: Exception) {
                    Log.e("BiomarkerAI", "BATCH FAIL: $currentPage", e)
                }
                currentPage += batchSize
            }

            val finalResults = markerMap.values.toList()
            if (finalResults.isNotEmpty()) Result.success(finalResults) else Result.failure(Exception("No biomarkers found."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun generateAIResponse(messages: List<ChatMessage>, userContext: String, currentImagesBase64: List<String>): Result<String> = withContext(Dispatchers.IO) {
        val effectiveApiKey = apiKey.ifBlank { "" }
        return@withContext try {
            val userQuery = messages.lastOrNull { it.isFromUser }?.content ?: ""
            
            // 0. Handle "Raw" or non-chatbot contexts if necessary
            val isChatbotRequest = userContext != "Generating dashboard insights"

            // 1. Retrieve Data (only if it's a chatbot request to save latency/tokens)
            var statsContext = ""
            var biomarkerContext = ""
            var reportContext = ""
            var hasAnyData = false

            if (isChatbotRequest) {
                val todayStr = dateFormat.format(Date())
                val biomarkers = biomarkerDao.getAllBiomarkers().firstOrNull()?.map { it.toDomain() } ?: emptyList()
                val healthScore = getTodayHealthScore().firstOrNull()
                val activity = activityRepository.getTodayActivity().firstOrNull() ?: ActivityData()
                val water = hydrationRepository.getTodayIntake().firstOrNull() ?: 0
                val nutritionCals = nutritionRepository.getTodayCalories().firstOrNull() ?: 0
                val sleep = getTodaySleep().firstOrNull() ?: SleepData()
                
                // 2. RAG - Find relevant report chunks
                val allChunks = reportChunkDao.getAllChunks().map { entity ->
                    val embeddingArray = try {
                        val jsonArray = JSONArray(entity.embeddingJson)
                        FloatArray(jsonArray.length()) { i -> jsonArray.getDouble(i).toFloat() }
                    } catch(e: Exception) { FloatArray(0) }
                    ReportChunk(entity.chunkId, entity.text, embeddingArray)
                }
                
                val relevantChunksText = if (allChunks.isNotEmpty() && userQuery.isNotBlank()) {
                    val queryEmbedding = ReportProcessorUtil.generateEmbedding(userQuery)
                    val results = VectorSearchHelper.search(queryEmbedding, allChunks, topK = 3)
                    results.filter { it.second > 0.6f }.joinToString("\n---\n") { it.first.text }
                } else ""

                if (biomarkers.isNotEmpty()) {
                    biomarkerContext = "BIOMARKERS:\n" + biomarkers.joinToString("\n") { 
                        "- ${it.name}: ${it.value} ${it.unit} (Normal: ${it.normalMin}-${it.normalMax}, Status: ${it.status.displayName})"
                    }
                }

                statsContext = """
                    TODAY'S STATS ($todayStr):
                    - Health Score: ${healthScore?.overallScore ?: "No score available"}
                    - Steps: ${activity.totalSteps} (Category: Slow: ${activity.slowWalkSteps}, Normal: ${activity.normalWalkSteps}, Brisk: ${activity.briskWalkSteps}, Run: ${activity.runningSteps})
                    - Distance: ${"%.2f".format(activity.distanceKm)} km
                    - Calories Burned: ${activity.caloriesBurned} kcal
                    - Water Intake: $water ml
                    - Food Calories: $nutritionCals kcal
                    - Sleep Duration: ${"%.1f".format(sleep.durationHours)} hours
                """.trimIndent()

                if (relevantChunksText.isNotBlank()) {
                    reportContext = "RELEVANT HEALTH REPORT INFO:\n$relevantChunksText"
                }

                hasAnyData = biomarkers.isNotEmpty() || water > 0 || activity.totalSteps > 0 || nutritionCals > 0 || sleep.durationHours > 0f || relevantChunksText.isNotBlank()
            }

            // 4. Construct System Prompt
            val finalSystemPrompt = if (isChatbotRequest) {
                """
                    You are DeepVitals AI, a friendly and expert health companion. 
                    Your goal is to provide personalized wellness advice using the user's health data provided below.
                    
                    ${if (hasAnyData) "AVAILABLE USER DATA:\n$statsContext\n\n$biomarkerContext\n\n$reportContext" else "I do not yet have enough DeepVitals data to provide personalized insights. Continue using the app to build your health profile."}

                    RESPONSE RULES:
                    - Use the data above to answer questions. Be specific with numbers.
                    - If the user asks follow-up questions (using words like "it", "that", "this"), refer back to the conversation history.
                    - Maintain a motivating, supportive, and clinical-grade yet human-friendly persona.
                    - Never diagnose or provide medical prescriptions. Focus on lifestyle, nutrition, and fitness.
                    - If the data is missing for a specific question, tell the user what they need to track in the app to get that insight.
                    
                    FORMATTING RULES:
                    - DO NOT use any markdown formatting. No bold (**), no italics (*), no headers (#).
                    - Use plain text with clear spacing and line breaks.
                    - Use "•" for bullet points.
                    - Use "✓" for completed items or achievements.
                    - Use "→" for specific recommendations.
                    - Keep responses clean, mobile-friendly, and professional.
                """.trimIndent()
            } else {
                "You are an expert health data analyst. Provide responses in the format requested by the user. If they ask for JSON, return ONLY JSON."
            }

            // 5. Prepare Message Thread (Last 15 messages for memory)
            val apiMessages = messages.takeLast(15).map { msg ->
                val role = if (msg.isFromUser) "user" else "assistant"
                if (msg.isFromUser && currentImagesBase64.isNotEmpty() && msg == messages.last()) {
                    AIMessageDto(role = role, content = com.deepholistics.deepvitals.data.remote.api.imageContent(currentImagesBase64.first(), msg.content))
                } else {
                    AIMessageDto(role = role, content = com.deepholistics.deepvitals.data.remote.api.textContent(msg.content))
                }
            }

            val request = AIRequest(
                model = "claude-sonnet-4-6",
                max_tokens = 1024,
                system = finalSystemPrompt,
                messages = apiMessages
            )
            
            val response = api.sendMessage(apiKey = effectiveApiKey, request = request)
            val rawAiText = response.getText().trim()
            
            // If it's a dashboard request, we want the raw response (might be JSON)
            // But we still strip backticks just in case Claude included them
            val cleanJsonIfAny = rawAiText
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            if (!isChatbotRequest) {
                return@withContext Result.success(cleanJsonIfAny)
            }

            // For chatbot, we do extra cleanup for display
            val cleanAiText = cleanJsonIfAny
                .replace("**", "")
                .replace("__", "")
                .replace("###", "")
                .replace("##", "")
                .replace("#", "")
                .replace("* ", "• ")
            
            Log.d("ChatAI", "Claude Response: $cleanAiText")
            Result.success(cleanAiText)
            
        } catch (e: Exception) { 
            Log.e("ChatAI", "AI Response generation failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun analyzeFoodImage(base64Image: String): Result<NutritionEntry> = withContext(Dispatchers.IO) {
        val effectiveApiKey = apiKey.ifBlank { "" }
        return@withContext try {
            val prompt = """
                You are an expert Indian food nutrition analyst. 
                Your only job is to identify food, convert quantity to grams, and return accurate base nutrition values.

                You must return a valid JSON with protein, carbohydrates, and fat. Never return empty values.
                Always return a number, never null or zero unless the food genuinely has no calories.

                ===================================================
                SECTION 1: STANDARD VESSEL & PORTION WEIGHTS
                ===================================================
                SPOONS: 1 tsp = 5g, 1 tbsp = 15g, 1 ladle = 100ml
                SCOOPS: Fluffy grains = 130g, Dense wet items = 160g, Thick gravy = 150g
                PLATES: 1 katori = 150g, quarter plate = 175g, half plate = 275g, full plate = 450g

                ===================================================
                SECTION 2: FIXED PIECE WEIGHTS FOR INDIAN DISHES
                ===================================================
                Idli: homemade 45g, restaurant 55g
                Plain dosa: homemade 45g, restaurant 80g
                Masala dosa: homemade 120g, restaurant 220g
                Chapati/phulka: homemade 37g, restaurant 50g
                Malabar parotta: 120g, Butter naan: 140g
                Poori: 30g, Medu vada: homemade 45g, restaurant 75g
                Samosa: 80g, Paneer cube: 25g

                ===================================================
                SECTION 3: NUTRITION DATABASE PER 100G (BASE VALUES)
                ===================================================
                Cooked white rice: prot 2.7, carb 28, fat 0.3
                Biryani with meat: prot 12, carb 22, fat 8
                Chapati: prot 8.0, carb 55, fat 4.0
                Veg kurma: prot 3.0, carb 12, fat 6.0
                Dal cooked: prot 9, carb 20, fat 0.4
                Plain dosa: prot 3.8, carb 23, fat 3.7
                Idli: prot 1.8, carb 12.1, fat 0.1

                ===================================================
                SECTION 4: OUTPUT FORMAT
                ===================================================
                Return ONLY this JSON, no markdown, no extra text:
                {
                  "foodName": "exact dish description",
                  "calculatedGrams": 200.0,
                  "preparationType": "HOMEMADE or RESTAURANT",
                  "confidence": "high or medium or low",
                  "basePer100g": {
                    "protein": 3.8,
                    "carbohydrates": 23.0,
                    "fat": 3.7
                  },
                  "totalNutrition": {
                    "protein": 7.6,
                    "carbohydrates": 46.0,
                    "fat": 7.4,
                    "calories": 285.0
                  }
                }

                INSTRUCTIONS:
                - Return RAW BASE nutrition values per 100g.
                - DO NOT apply any preparation multipliers (0.8x or 1.3x) yourself.
                - For totalNutrition calculate as: (basePer100g * calculatedGrams) / 100.
                - Calories = (protein * 4) + (carbs * 4) + (fat * 9).
            """.trimIndent()
            
            val request = AIRequest(
                model = "claude-sonnet-4-6",
                max_tokens = 2048,
                messages = listOf(
                    AIMessageDto(
                        role = "user",
                        content = com.deepholistics.deepvitals.data.remote.api.imageContent(base64Image, prompt)
                    )
                )
            )
            Log.d("NutritionAI", "Sending request to Claude...")
            val response = api.sendMessage(apiKey = effectiveApiKey, request = request)
            Log.d("NutritionAI", "Raw Claude response: ${response.getText()}")
            val rawText = response.getText().trim()
            val cleanJson = rawText.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val root = JSONObject(cleanJson)

            val foodName = root.optString("foodName", "Unknown")
            val grams = root.optDouble("calculatedGrams", 100.0).toFloat()
            val conf = root.optString("confidence", "low")
            
            val totalNutr = root.getJSONObject("totalNutrition")
            val claudeProtein = totalNutr.optDouble("protein", 0.0).toFloat()
            val claudeCarbs = totalNutr.optDouble("carbohydrates", 0.0).toFloat()
            val claudeFat = totalNutr.optDouble("fat", 0.0).toFloat()
            val preparationType = root.getString("preparationType")

            // Step 2 - Apply preparation multiplier to fat only
            val finalFat = when (preparationType) {
                "HOMEMADE" -> claudeFat * 0.8f
                "RESTAURANT" -> claudeFat * 1.3f
                else -> claudeFat
            }

            // Step 3 - Recalculate calories using Atwater formula
            val finalCalories = (claudeProtein * 4f) + (claudeCarbs * 4f) + (finalFat * 9f)

            Result.success(NutritionEntry(
                foodName = foodName,
                calories = finalCalories.toInt(),
                proteinG = claudeProtein,
                carbsG = claudeCarbs,
                fatsG = finalFat,
                confidence = conf,
                estimatedGrams = grams,
                isHomemade = preparationType == "HOMEMADE"
            ))
        } catch (e: Exception) {
            Log.e("NutritionAI", "Food analysis failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun analyzeFoodText(foodName: String, quantity: Float): Result<NutritionEntry> = withContext(Dispatchers.IO) {
        val effectiveApiKey = apiKey.ifBlank { "" }
        return@withContext try {
            val quantityPrefix = if (quantity > 0f && quantity != 1f) "${quantity.toInt()} " else ""
            val input = (quantityPrefix + foodName).lowercase()
                .replace("tsp", "5g").replace("teaspoon", "5g")
                .replace("tbsp", "15g").replace("tablespoon", "15g")
                .replace("scoop of rice", "130g rice").replace("scoop of biryani", "160g biryani")
                .replace("full plate", "400g").replace("half plate", "275g")
            
            val prompt = """
                The user has entered: $input
                Identify food and return RAW BASE nutrition values per 100g.
                
                You are an expert Indian food nutrition analyst.
                ===================================================
                SECTION 1: PORTION WEIGHTS
                ===================================================
                Idli: homemade 45g, restaurant 55g
                Dosa: homemade 45g, restaurant 80g
                Chapati: homemade 37g, restaurant 50g
                
                SECTION 2: BASE DATABASE PER 100G
                ===================================================
                Chapati: prot 8, carb 55, fat 4
                Veg kurma: prot 3, carb 10, fat 4
                Biryani: prot 12, carb 22, fat 8

                ===================================================
                SECTION 3: OUTPUT FORMAT
                ===================================================
                Return ONLY JSON:
                {
                  "foodName": "exact dish description",
                  "calculatedGrams": 200.0,
                  "preparationType": "HOMEMADE or RESTAURANT",
                  "confidence": "high",
                  "basePer100g": { "protein": 0.0, "carbohydrates": 0.0, "fat": 0.0 },
                  "totalNutrition": { "protein": 0.0, "carbohydrates": 0.0, "fat": 0.0, "calories": 0.0 }
                }

                INSTRUCTIONS:
                - Return RAW BASE nutrition values per 100g.
                - DO NOT apply multipliers yourself.
                - For totalNutrition calculate as: (basePer100g * calculatedGrams) / 100.
                - Calories = (protein * 4) + (carbs * 4) + (fat * 9).
            """.trimIndent()
            
            val request = AIRequest(
                model = "claude-sonnet-4-6",
                max_tokens = 2048,
                messages = listOf(AIMessageDto(role = "user", content = com.deepholistics.deepvitals.data.remote.api.textContent(prompt)))
            )
            Log.d("NutritionAI", "Sending request...")
            val response = api.sendMessage(apiKey = effectiveApiKey, request = request)
            val cleanJson = response.getText().trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val root = JSONObject(cleanJson)

            val grams = root.optDouble("calculatedGrams", 100.0).toFloat()
            val totalNutr = root.getJSONObject("totalNutrition")
            val claudeProtein = totalNutr.optDouble("protein", 0.0).toFloat()
            val claudeCarbs = totalNutr.optDouble("carbohydrates", 0.0).toFloat()
            val claudeFat = totalNutr.optDouble("fat", 0.0).toFloat()
            val preparationType = root.getString("preparationType")

            // Step 2 - Apply preparation multiplier to fat only
            val finalFat = when (preparationType) {
                "HOMEMADE" -> claudeFat * 0.8f
                "RESTAURANT" -> claudeFat * 1.3f
                else -> claudeFat
            }

            // Step 3 - Recalculate calories using Atwater formula
            val finalCalories = (claudeProtein * 4f) + (claudeCarbs * 4f) + (finalFat * 9f)

            Result.success(NutritionEntry(
                foodName = root.optString("foodName", foodName),
                calories = finalCalories.toInt(),
                proteinG = claudeProtein,
                carbsG = claudeCarbs,
                fatsG = finalFat,
                confidence = root.optString("confidence", "high"),
                estimatedGrams = grams,
                isHomemade = preparationType == "HOMEMADE"
            ))
        } catch (e: Exception) {
            Log.e("NutritionAI", "Failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun getMockAIResponse(userMessage: String): String = "Caring response."
}
