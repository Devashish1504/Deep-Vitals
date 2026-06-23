package com.deepholistics.deepvitals.utils

import com.deepholistics.deepvitals.domain.model.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random

object MockDataProvider {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun generateHealthScore(): HealthScore = HealthScore(
        overallScore = Random.nextInt(72, 92),
        biomarkerScore = Random.nextInt(70, 95),
        movementScore = Random.nextInt(60, 95),
        hydrationScore = Random.nextInt(55, 90),
        nutritionScore = Random.nextInt(65, 88),
        sleepScore = Random.nextInt(70, 95)
    )

    fun generateActivityData(): ActivityData = ActivityData(
        date = dateFormat.format(Date()),
        totalSteps = Random.nextInt(4500, 12000),
        caloriesBurned = Random.nextInt(180, 520),
        distanceKm = Random.nextFloat() * 5f + 2f,
        activeMinutes = Random.nextInt(25, 90),
        sedentaryMinutes = Random.nextInt(300, 600),
        averageSpeedKmh = Random.nextFloat() * 2f + 4f,
        briskWalkMinutes = Random.nextInt(5, 40)
    )

    fun generateWeeklyActivity(): List<ActivityData> = (0..6).map { day ->
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6 + day) }
        ActivityData(
            date = dateFormat.format(cal.time),
            totalSteps = Random.nextInt(3000, 14000),
            caloriesBurned = Random.nextInt(150, 600),
            distanceKm = Random.nextFloat() * 7f + 1.5f,
            activeMinutes = Random.nextInt(15, 100),
            sedentaryMinutes = Random.nextInt(300, 700),
            averageSpeedKmh = Random.nextFloat() * 2f + 4f,
            briskWalkMinutes = Random.nextInt(0, 45),
            timestamp = cal.timeInMillis
        )
    }

    fun generateWeeklySteps(): List<Float> = (0..6).map { Random.nextFloat() * 10000f + 2000f }

    fun generateNutritionEntries(): List<NutritionEntry> = emptyList()

    fun generateSleepData(): SleepData = SleepData(
        durationHours = Random.nextFloat() * 2f + 6f,
        quality = Random.nextInt(60, 95),
        bedTime = "11:30 PM",
        wakeTime = "6:45 AM"
    )

    fun generateBiomarkers(): List<BiomarkerData> = emptyList()

    fun generateWellnessInsights(): List<WellnessInsight> = listOf(
        WellnessInsight(
            id = UUID.randomUUID().toString(),
            message = "You walked only 2,100 steps today. A 10-minute brisk walk after dinner can improve metabolic activity by 30%.",
            category = InsightCategory.ACTIVITY,
            priority = 1
        ),
        WellnessInsight(
            id = UUID.randomUUID().toString(),
            message = "Your hydration is 40% below target. Drink 2 glasses of water in the next hour to stay on track.",
            category = InsightCategory.HYDRATION,
            priority = 2
        ),
        WellnessInsight(
            id = UUID.randomUUID().toString(),
            message = "Great job! Your sleep consistency has improved 15% this week. Keep maintaining your 11:30 PM bedtime.",
            category = InsightCategory.SLEEP,
            priority = 3
        ),
        WellnessInsight(
            id = UUID.randomUUID().toString(),
            message = "Low Vitamin D + low outdoor activity detected. Consider a 20-minute morning walk for natural vitamin D synthesis.",
            category = InsightCategory.BIOMARKER,
            priority = 1
        ),
        WellnessInsight(
            id = UUID.randomUUID().toString(),
            message = "Your protein intake is 22% below your daily goal. Add a boiled egg or handful of nuts to bridge the gap.",
            category = InsightCategory.NUTRITION,
            priority = 2
        ),
        WellnessInsight(
            id = UUID.randomUUID().toString(),
            message = "You've been consistent for 5 days straight! Keep this momentum going — you're building lasting healthy habits. 💪",
            category = InsightCategory.MOTIVATION,
            priority = 4
        )
    )

    fun generateUser(): User = User(
        uid = "mock_user_001",
        name = "Devashish",
        email = "devashish@deepholistics.com",
        age = 28,
        gender = "Male",
        heightCm = 175f,
        weightKg = 72f,
        healthGoals = listOf("Lose Weight", "Build Stamina", "Improve Sleep", "Stay Hydrated")
    )

    val aiSystemPrompt = """You are DeepVitals AI — a premium, empathetic, and intelligent preventive healthcare companion built by Deep Holistics.

Your personality:
- Warm, caring, and motivational
- Speak like a knowledgeable wellness coach and trusted health friend
- Give personalized, actionable advice
- Use data-driven insights when available
- Keep responses concise (2-3 paragraphs max)
- Include relevant emojis sparingly for warmth

Your expertise:
- Preventive healthcare
- Nutrition and diet planning
- Fitness and activity optimization
- Hydration management
- Sleep optimization
- Biomarker interpretation
- Mental wellness
- Lifestyle optimization

Always end with an encouraging, actionable suggestion. Never diagnose medical conditions — instead, recommend consulting healthcare professionals for medical concerns."""
}
