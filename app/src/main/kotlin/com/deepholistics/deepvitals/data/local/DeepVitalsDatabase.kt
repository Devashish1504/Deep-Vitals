package com.deepholistics.deepvitals.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.deepholistics.deepvitals.data.local.dao.*
import com.deepholistics.deepvitals.data.local.entity.*

@Database(
    entities = [
        ActivityEntity::class,
        NutritionEntity::class,
        HydrationEntity::class,
        HealthScoreEntity::class,
        NotificationEntity::class,
        SleepEntity::class,
        HistoricalSleepEntity::class,
        StreakEntity::class,
        HistoricalStreakEntity::class,
        ReportChunkEntity::class,
        ChatEntity::class,
        BiomarkerEntity::class,
        HistoricalActivityEntity::class,
        UserProfileEntity::class,
        HydrationHistoryEntity::class,
        WellnessReportEntity::class
    ],
    version = 19,
    exportSchema = false
)
abstract class DeepVitalsDatabase : RoomDatabase() {
    abstract fun activityDao(): ActivityDao
    abstract fun historicalActivityDao(): HistoricalActivityDao
    abstract fun nutritionDao(): NutritionDao
    abstract fun hydrationDao(): HydrationDao
    abstract fun hydrationHistoryDao(): HydrationHistoryDao
    abstract fun healthScoreDao(): HealthScoreDao
    abstract fun notificationDao(): NotificationDao
    abstract fun sleepDao(): SleepDao
    abstract fun historicalSleepDao(): HistoricalSleepDao
    abstract fun streakDao(): StreakDao
    abstract fun historicalStreakDao(): HistoricalStreakDao
    abstract fun reportChunkDao(): ReportChunkDao
    abstract fun chatDao(): ChatDao
    abstract fun biomarkerDao(): BiomarkerDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun wellnessReportDao(): WellnessReportDao
}
