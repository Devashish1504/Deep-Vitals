package com.deepholistics.deepvitals.domain.model

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val age: Int = 0,
    val gender: String = "",
    val heightCm: Float = 0f,
    val weightKg: Float = 0f,
    val profileImageUrl: String = "",
    val healthGoals: List<String> = emptyList(),
    val joinedDate: Long = System.currentTimeMillis()
) {
    val bmi: Float
        get() {
            if (heightCm <= 0f || weightKg <= 0f) return 0f
            val heightM = heightCm / 100f
            return weightKg / (heightM * heightM)
        }

    val bmiCategory: String
        get() = when {
            bmi < 18.5f -> "Underweight"
            bmi < 25f -> "Normal"
            bmi < 30f -> "Overweight"
            else -> "Obese"
        }
}

data class HealthScore(
    val overallScore: Int = 0,
    val biomarkerScore: Int = 0,
    val movementScore: Int = 0,
    val hydrationScore: Int = 0,
    val nutritionScore: Int = 0,
    val sleepScore: Int = 0,
    val date: Long = System.currentTimeMillis()
) {
    val statusLabel: String
        get() = when {
            overallScore >= 90 -> "Excellent"
            overallScore >= 80 -> "Very Good"
            overallScore >= 70 -> "Good"
            overallScore >= 60 -> "Needs Improvement"
            else -> "High Attention Required"
        }
}

data class ActivityData(
    val date: String = "",
    val totalSteps: Int = 0,
    val slowWalkSteps: Int = 0,
    val normalWalkSteps: Int = 0,
    val briskWalkSteps: Int = 0,
    val runningSteps: Int = 0,
    val distanceKm: Float = 0f,
    val activeMinutes: Int = 0,
    val briskWalkMinutes: Int = 0,
    val caloriesBurned: Int = 0,
    val averageSpeedKmh: Float = 0f,
    val sedentaryMinutes: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

data class NutritionEntry(
    val id: Long = 0,
    val mealType: MealType = MealType.BREAKFAST,
    val foodName: String = "",
    val calories: Int = 0,
    val proteinG: Float = 0f,
    val carbsG: Float = 0f,
    val fatsG: Float = 0f,
    val fiberG: Float = 0f,
    val confidence: String = "low",
    val estimatedGrams: Float = 100f,
    val isHomemade: Boolean = true,
    val dishBreakdown: List<DishNutrition> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

data class DishNutrition(
    val name: String,
    val grams: Float,
    val proteinG: Float,
    val carbsG: Float,
    val fatsG: Float,
    val calories: Int
)

enum class MealType(val displayName: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACK("Snack")
}

data class HydrationEntry(
    val id: Long = 0,
    val amountMl: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

data class BiomarkerData(
    val id: Long = 0,
    val name: String = "",
    val value: Float = 0f,
    val unit: String = "",
    val normalMin: Float = 0f,
    val normalMax: Float = 0f,
    val category: String = "",
    val testType: BiomarkerTestType = BiomarkerTestType.BLOOD,
    val recommendation: String = "",
    val lastUpdated: Long = System.currentTimeMillis()
) {
    val status: BiomarkerStatus
        get() = when {
            value < normalMin -> BiomarkerStatus.LOW
            value > normalMax -> BiomarkerStatus.HIGH
            else -> BiomarkerStatus.NORMAL
        }
}

enum class BiomarkerTestType(val displayName: String) {
    BLOOD("Blood Test"),
    GUT("Gut Test"),
    GENE("Gene Test")
}

enum class BiomarkerStatus(val displayName: String) {
    LOW("Low"),
    NORMAL("Normal"),
    HIGH("High")
}

data class WellnessInsight(
    val id: String = "",
    val message: String = "",
    val category: InsightCategory = InsightCategory.GENERAL,
    val priority: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

enum class InsightCategory(val displayName: String) {
    GENERAL("General"),
    ACTIVITY("Activity"),
    NUTRITION("Nutrition"),
    HYDRATION("Hydration"),
    SLEEP("Sleep"),
    BIOMARKER("Biomarker"),
    MOTIVATION("Motivation")
}

data class ChatMessage(
    val id: String = "",
    val content: String = "",
    val isFromUser: Boolean = true,
    val timestamp: Long = System.currentTimeMillis(),
    val imageUris: List<String> = emptyList()
)

data class SleepData(
    val durationHours: Float = 0f,
    val quality: Int = 0,
    val bedTime: String = "",
    val wakeTime: String = "",
    val date: Long = System.currentTimeMillis()
)

data class Streaks(
    val hydrationStreak: Int = 0,
    val stepsStreak: Int = 0,
    val calorieStreak: Int = 0,
    val healthStreak: Int = 0,
    val todayHydrationGoalAchieved: Boolean = false,
    val todayStepsGoalAchieved: Boolean = false,
    val todayCalorieGoalAchieved: Boolean = false,
    val todayHealthGoalAchieved: Boolean = false
)

data class HealthGoalSuggestion(
    val waterTargetMl: Int,
    val stepsTarget: Int,
    val sleepTargetHours: Float,
    val calorieTarget: Int,
    val healthGoals: List<String>,
    val explanations: GoalExplanations
)

data class GoalExplanations(
    val water: String,
    val steps: String,
    val sleep: String,
    val calories: String,
    val goals: String
)

data class WellnessReport(
    val summary: String,
    val focusAreas: List<String>,
    val weekScore: Int,
    val lastUpdated: Long
)

data class ReportChunk(
    val id: String,
    val text: String,
    val embedding: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as ReportChunk
        if (id != other.id) return false
        if (text != other.text) return false
        if (!embedding.contentEquals(other.embedding)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + text.hashCode()
        result = 31 * result + embedding.contentHashCode()
        return result
    }
}
