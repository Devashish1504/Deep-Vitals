package com.deepholistics.deepvitals.data.local.dao

import androidx.room.*
import com.deepholistics.deepvitals.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activity_data WHERE date = :date LIMIT 1")
    fun getActivityByDate(date: String): Flow<ActivityEntity?>

    @Query("SELECT * FROM activity_data")
    fun getAllActivity(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activity_data")
    suspend fun getAllActivitySync(): List<ActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityEntity)

    @Update
    suspend fun updateActivity(activity: ActivityEntity)

    @Query("DELETE FROM activity_data")
    suspend fun deleteAll()

    @Query("DELETE FROM activity_data WHERE date < :date")
    suspend fun deleteActivityBefore(date: String)
}

@Dao
interface HistoricalActivityDao {
    @Query("SELECT * FROM historical_activity ORDER BY date DESC LIMIT 30")
    fun getLast30Days(): Flow<List<HistoricalActivityEntity>>

    @Query("SELECT * FROM historical_activity ORDER BY date DESC LIMIT 7")
    fun getLast7Days(): Flow<List<HistoricalActivityEntity>>

    @Query("SELECT * FROM historical_activity WHERE date >= :startDate ORDER BY date ASC")
    fun getActivityAfter(startDate: String): Flow<List<HistoricalActivityEntity>>

    @Query("SELECT * FROM historical_activity WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): HistoricalActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistorical(data: HistoricalActivityEntity)
}

@Dao
interface NutritionDao {
    @Query("SELECT * FROM nutrition_entries WHERE timestamp >= :startOfDay AND timestamp < :endOfDay ORDER BY timestamp ASC")
    fun getTodayNutrition(startOfDay: Long, endOfDay: Long): Flow<List<NutritionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNutrition(entry: NutritionEntity)

    @Delete
    suspend fun deleteNutrition(entry: NutritionEntity)

    @Query("SELECT SUM(calories) FROM nutrition_entries WHERE timestamp >= :startOfDay AND timestamp < :endOfDay")
    fun getTodayCalories(startOfDay: Long, endOfDay: Long): Flow<Int?>

    @Query("DELETE FROM nutrition_entries")
    suspend fun deleteAll()
}

@Dao
interface HydrationDao {
    @Query("SELECT * FROM hydration_entries WHERE timestamp >= :startOfDay AND timestamp < :endOfDay ORDER BY timestamp ASC")
    fun getTodayHydration(startOfDay: Long, endOfDay: Long): Flow<List<HydrationEntity>>

    @Query("SELECT SUM(amountMl) FROM hydration_entries WHERE timestamp >= :startOfDay AND timestamp < :endOfDay")
    fun getTodayWaterIntake(startOfDay: Long, endOfDay: Long): Flow<Int?>

    @Query("SELECT SUM(amountMl) FROM hydration_entries WHERE timestamp >= :startOfDay AND timestamp < :endOfDay")
    suspend fun getTodayWaterIntakeSync(startOfDay: Long, endOfDay: Long): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHydration(entry: HydrationEntity)

    @Delete
    suspend fun deleteHydration(entry: HydrationEntity)

    @Query("DELETE FROM hydration_entries")
    suspend fun deleteAll()
}

@Dao
interface HydrationHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(data: HydrationHistoryEntity)

    @Query("SELECT * FROM hydration_history WHERE date = :date LIMIT 1")
    suspend fun getHistoryByDate(date: String): HydrationHistoryEntity?

    @Query("SELECT * FROM hydration_history ORDER BY date DESC LIMIT 30")
    fun getLast30Days(): Flow<List<HydrationHistoryEntity>>

    @Query("SELECT * FROM hydration_history WHERE date >= :startDate ORDER BY date ASC")
    fun getHistoryAfter(startDate: String): Flow<List<HydrationHistoryEntity>>
}

@Dao
interface WellnessReportDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: WellnessReportEntity)

    @Query("SELECT * FROM wellness_reports WHERE id = 1")
    fun getLatestReport(): Flow<WellnessReportEntity?>
}

@Dao
interface HealthScoreDao {
    @Query("SELECT * FROM health_scores WHERE date >= :startOfDay AND date < :endOfDay LIMIT 1")
    fun getTodayScore(startOfDay: Long, endOfDay: Long): Flow<HealthScoreEntity?>

    @Query("SELECT * FROM health_scores ORDER BY date DESC LIMIT 7")
    fun getWeeklyScores(): Flow<List<HealthScoreEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(score: HealthScoreEntity)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    fun getAllNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun getUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllAsRead()

    @Delete
    suspend fun deleteNotification(notification: NotificationEntity)

    @Query("DELETE FROM notifications")
    suspend fun clearAll()
}

@Dao
interface SleepDao {
    @Query("SELECT * FROM sleep_entries WHERE date = :date LIMIT 1")
    fun getSleepByDate(date: String): Flow<SleepEntity?>

    @Query("SELECT * FROM sleep_entries WHERE endTime = 0 ORDER BY startTime DESC LIMIT 1")
    fun getActiveSessionFlow(): Flow<SleepEntity?>

    @Query("SELECT * FROM sleep_entries WHERE endTime = 0 ORDER BY startTime DESC LIMIT 1")
    suspend fun getActiveSession(): SleepEntity?

    @Query("SELECT * FROM sleep_entries")
    suspend fun getAllSleepSync(): List<SleepEntity>

    @Query("SELECT * FROM sleep_entries ORDER BY timestamp DESC LIMIT 7")
    fun getRecentSleep(): Flow<List<SleepEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSleep(entry: SleepEntity)

    @Update
    suspend fun updateSleep(entry: SleepEntity)

    @Delete
    suspend fun deleteSleep(entry: SleepEntity)

    @Query("DELETE FROM sleep_entries")
    suspend fun deleteAll()
}

@Dao
interface HistoricalSleepDao {
    @Query("SELECT * FROM historical_sleep ORDER BY date DESC LIMIT 7")
    fun getLast7Days(): Flow<List<HistoricalSleepEntity>>

    @Query("SELECT * FROM historical_sleep WHERE date >= :startDate ORDER BY date ASC")
    fun getSleepAfter(startDate: String): Flow<List<HistoricalSleepEntity>>

    @Query("SELECT * FROM historical_sleep WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): HistoricalSleepEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistorical(data: HistoricalSleepEntity)
}

@Dao
interface ReportChunkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(chunks: List<ReportChunkEntity>)

    @Query("SELECT * FROM report_chunks")
    suspend fun getAllChunks(): List<ReportChunkEntity>

    @Query("DELETE FROM report_chunks")
    suspend fun deleteAll()
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<ChatEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAllMessages()

    @Query("DELETE FROM chat_messages WHERE timestamp >= :startOfDay AND timestamp <= :endOfDay")
    suspend fun deleteMessagesByDateRange(startOfDay: Long, endOfDay: Long)
}

@Dao
interface BiomarkerDao {
    @Query("SELECT * FROM biomarkers ORDER BY lastUpdated DESC")
    fun getAllBiomarkers(): Flow<List<BiomarkerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(biomarkers: List<BiomarkerEntity>)

    @Query("DELETE FROM biomarkers")
    suspend fun deleteAll()
}

@Dao
interface StreakDao {
    @Query("SELECT * FROM streaks WHERE id = 1")
    fun getStreaks(): Flow<StreakEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStreak(streak: StreakEntity)

    @Query("UPDATE streaks SET hydrationStreak = :count, todayHydrationGoalAchieved = :isMet, lastUpdatedDate = :date WHERE id = 1")
    suspend fun updateHydrationStreak(count: Int, isMet: Boolean, date: String)

    @Query("UPDATE streaks SET stepsStreak = :count, todayStepsGoalAchieved = :isMet, lastUpdatedDate = :date WHERE id = 1")
    suspend fun updateStepsStreak(count: Int, isMet: Boolean, date: String)

    @Query("UPDATE streaks SET calorieStreak = :count, todayCalorieGoalAchieved = :isMet, lastUpdatedDate = :date WHERE id = 1")
    suspend fun updateCalorieStreak(count: Int, isMet: Boolean, date: String)
}

@Dao
interface HistoricalStreakDao {
    @Query("SELECT * FROM historical_streaks WHERE type = :type ORDER BY timestamp DESC LIMIT 30")
    fun getHistoryByType(type: String): Flow<List<HistoricalStreakEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistorical(data: HistoricalStreakEntity)
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE uid = :uid")
    fun getUserProfile(uid: String): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: UserProfileEntity)

    @Update
    suspend fun updateProfile(profile: UserProfileEntity)

    @Query("DELETE FROM user_profile")
    suspend fun deleteAll()
}
