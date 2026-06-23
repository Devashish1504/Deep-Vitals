package com.deepholistics.deepvitals.domain.repository

import com.deepholistics.deepvitals.domain.model.*
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val isLoggedIn: Boolean
    val currentUserId: String?
    suspend fun login(email: String, password: String): Result<User>
    suspend fun signup(name: String, email: String, password: String): Result<User>
    suspend fun sendPasswordReset(email: String): Result<Unit>
    suspend fun logout()
    suspend fun getCurrentUser(): User?
    suspend fun updateProfile(name: String, heightCm: Float, weightKg: Float, gender: String): Result<Unit>
    suspend fun deleteAccount(): Result<Unit>
}

interface HealthRepository {
    fun getTodayHealthScore(): Flow<HealthScore?>
    fun getWeeklyScores(): Flow<List<HealthScore>>
    fun getTodaySleep(): Flow<SleepData?>
    fun getSleepForDisplay(): Flow<SleepData?>
    fun getMostRecentCompletedSleep(): Flow<SleepData?>
    fun getWeeklySleep(): Flow<List<SleepData>>
    fun getCurrentWeekSleep(): Flow<List<SleepData>>
    fun getSleepConsistency(): Flow<String>
    fun getAverageBedtime(): Flow<Long?>
    fun getWellnessInsights(): Flow<List<WellnessInsight>>
    fun getBiomarkers(): Flow<List<BiomarkerData>>
    suspend fun startSleep(timestamp: Long)
    suspend fun endSleep(timestamp: Long)
    suspend fun addManualSleep(startTime: Long, endTime: Long, date: String)
    suspend fun deleteTodaySleep()
    suspend fun scheduleSleepReminder()
    suspend fun generateAIResponse(messages: List<ChatMessage>, userContext: String, currentImagesBase64: List<String> = emptyList()): Result<String>
    suspend fun analyzeFoodImage(base64Image: String): Result<NutritionEntry>
    suspend fun analyzeFoodText(foodName: String, quantity: Float = 1f): Result<NutritionEntry>
    suspend fun analyzeBiomarkerReport(base64Image: String): Result<List<BiomarkerData>>
    suspend fun analyzeBiomarkerPdf(context: android.content.Context, uri: android.net.Uri, onProgress: (Int, Int) -> Unit): Result<List<BiomarkerData>>
    suspend fun saveBiomarkers(biomarkers: List<BiomarkerData>): Result<Unit>
    suspend fun suggestHealthGoals(biomarkers: List<BiomarkerData>): Result<HealthGoalSuggestion>
    suspend fun deleteAllBiomarkers(): Result<Unit>
    suspend fun deleteAllData(): Result<Unit>
    suspend fun cleanupCorruptedSleep()
    fun getStreaks(): Flow<Streaks?>
    suspend fun checkGoalCompletion(type: String, currentProgress: Float)
    fun getWellnessReport(): Flow<WellnessReport?>
    suspend fun generateWeeklyWellnessReport(): Result<Unit>
}

interface ActivityRepository {
    fun getTodayActivity(): Flow<ActivityData?>
    fun getWeeklyActivity(): Flow<List<ActivityData>>
    fun getMonthlyActivity(): Flow<List<ActivityData>>
    fun getCurrentWeekToDate(): Flow<List<ActivityData>>
    fun getCurrentMonthToDate(): Flow<List<ActivityData>>
    suspend fun archiveTodayActivity()
    suspend fun archiveActivityBefore(date: String)
    suspend fun updateSteps(steps: Int)
    suspend fun deleteAll()
}

interface NutritionRepository {
    fun getTodayEntries(): Flow<List<NutritionEntry>>
    fun getTodayCalories(): Flow<Int>
    suspend fun addEntry(entry: NutritionEntry)
    suspend fun updateEntry(entry: NutritionEntry)
    suspend fun deleteEntry(entry: NutritionEntry)
    suspend fun deleteAll()
}

interface HydrationRepository {
    fun getTodayIntake(): Flow<Int>
    fun getTodayEntries(): Flow<List<HydrationEntry>>
    suspend fun addWater(amountMl: Int)
    suspend fun deleteEntry(entry: HydrationEntry)
    suspend fun deleteAll()
    suspend fun archiveTodayHydration()
}
