package com.deepholistics.deepvitals.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "activity_data")
data class ActivityEntity(
    @PrimaryKey
    val date: String, // Format: yyyy-MM-dd
    val totalSteps: Int = 0,
    val slowWalkSteps: Int = 0,
    val normalWalkSteps: Int = 0,
    val briskWalkSteps: Int = 0,
    val runningSteps: Int = 0,
    val distanceMeters: Float = 0f,
    val activeMinutes: Int = 0,
    val briskWalkMinutes: Int = 0,
    val caloriesBurned: Float = 0f,
    val averageSpeedKmh: Float = 0f,
    val sedentaryMinutes: Int = 0,
    val userWeightKg: Float = 70f,
    val userHeightCm: Float = 170f,
    val baselineSteps: Int = 0,
    val carryOverSteps: Int = 0,
    val lastSensorValue: Int = 0,
    val speedSum: Float = 0f,
    val speedCount: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "historical_activity")
data class HistoricalActivityEntity(
    @PrimaryKey
    val date: String,
    val totalSteps: Int,
    val slowWalkSteps: Int = 0,
    val normalWalkSteps: Int = 0,
    val briskWalkSteps: Int = 0,
    val runningSteps: Int = 0,
    val distanceMeters: Float,
    val activeMinutes: Int,
    val briskWalkMinutes: Int,
    val caloriesBurned: Float,
    val averageSpeedKmh: Float,
    val sedentaryMinutes: Int,
    val timestamp: Long
)

@Entity(tableName = "nutrition_entries")
data class NutritionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val mealType: String = "BREAKFAST",
    val foodName: String = "",
    val calories: Int = 0,
    val proteinG: Float = 0f,
    val carbsG: Float = 0f,
    val fatsG: Float = 0f,
    val fiberG: Float = 0f,
    val confidence: String = "low",
    val estimatedGrams: Float = 100f,
    val isHomemade: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "hydration_entries")
data class HydrationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amountMl: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "hydration_history")
data class HydrationHistoryEntity(
    @PrimaryKey
    val date: String, // yyyy-MM-dd
    val totalAmountMl: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "wellness_reports")
data class WellnessReportEntity(
    @PrimaryKey
    val id: Int = 1, // Singleton for weekly report
    val summary: String,
    val focusAreas: String, // Comma separated
    val weekScore: Int,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "health_scores")
data class HealthScoreEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val overallScore: Int = 0,
    val biomarkerScore: Int = 0,
    val movementScore: Int = 0,
    val hydrationScore: Int = 0,
    val nutritionScore: Int = 0,
    val sleepScore: Int = 0,
    val date: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val message: String,
    val type: String, // e.g. "WATER", "ACTIVITY", "NUTRITION", "AI"
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(tableName = "sleep_entries")
data class SleepEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String, // yyyy-MM-dd
    val startTime: Long,
    val endTime: Long = 0,
    val durationHours: Float = 0f,
    val qualityScore: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "historical_sleep")
data class HistoricalSleepEntity(
    @PrimaryKey
    val date: String,
    val startTime: Long,
    val endTime: Long,
    val durationHours: Float,
    val qualityScore: Int,
    val timestamp: Long
)

@Entity(tableName = "streaks")
data class StreakEntity(
    @PrimaryKey
    val id: Int = 1, // Singleton row
    val hydrationStreak: Int = 0,
    val stepsStreak: Int = 0,
    val calorieStreak: Int = 0,
    val healthStreak: Int = 0,
    val todayHydrationGoalAchieved: Boolean = false,
    val todayStepsGoalAchieved: Boolean = false,
    val todayCalorieGoalAchieved: Boolean = false,
    val todayHealthGoalAchieved: Boolean = false,
    val lastUpdatedDate: String = "" // yyyy-MM-dd
)

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey
    val uid: String,
    val name: String = "",
    val heightCm: Float = 170f,
    val weightKg: Float = 70f,
    val gender: String = "",
    val waterTargetMl: Int = 2000,
    val stepsTarget: Int = 10000,
    val sleepTargetHours: Float = 8f,
    val calorieTarget: Int = 2000,
    val healthGoalsJson: String = "[]" // Serialized List<String>
)

@Entity(tableName = "historical_streaks")
data class HistoricalStreakEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String,
    val type: String,
    val count: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "report_chunks")
data class ReportChunkEntity(
    @PrimaryKey
    val chunkId: String,
    val text: String,
    val embeddingJson: String // Serialized FloatArray
)

@Entity(tableName = "chat_messages")
data class ChatEntity(
    @PrimaryKey
    val id: String,
    val content: String,
    val isFromUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val imageUris: String = "" // Comma separated URIs
)

@Entity(tableName = "biomarkers", indices = [Index(value = ["name"], unique = true)])
data class BiomarkerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val value: Float,
    val unit: String,
    val normalMin: Float,
    val normalMax: Float,
    val category: String,
    val testType: String, // "BLOOD", "GUT", "GENE"
    val recommendation: String,
    val lastUpdated: Long = System.currentTimeMillis()
)
