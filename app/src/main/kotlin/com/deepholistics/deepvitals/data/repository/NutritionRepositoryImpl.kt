package com.deepholistics.deepvitals.data.repository

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.deepholistics.deepvitals.data.local.dao.NutritionDao
import com.deepholistics.deepvitals.data.local.entity.NutritionEntity
import com.deepholistics.deepvitals.domain.model.MealType
import com.deepholistics.deepvitals.domain.model.NutritionEntry
import com.deepholistics.deepvitals.domain.repository.NutritionRepository
import com.deepholistics.deepvitals.domain.repository.HealthRepository
import com.deepholistics.deepvitals.workers.DailyResetWorker
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NutritionRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val nutritionDao: NutritionDao,
    private val healthRepository: Lazy<HealthRepository>
) : NutritionRepository {

    init {
        scheduleDailyReset()
    }

    private fun scheduleDailyReset() {
        val dueDate = Calendar.getInstance()
        val currentDate = Calendar.getInstance()
        dueDate.set(Calendar.HOUR_OF_DAY, 0)
        dueDate.set(Calendar.MINUTE, 0)
        dueDate.set(Calendar.SECOND, 0)
        dueDate.set(Calendar.MILLISECOND, 0)
        if (dueDate.before(currentDate)) {
            dueDate.add(Calendar.HOUR_OF_DAY, 24)
        }
        val initialDelay = dueDate.timeInMillis - currentDate.timeInMillis

        val resetRequest = PeriodicWorkRequestBuilder<DailyResetWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "DailyNutritionReset",
            ExistingPeriodicWorkPolicy.KEEP,
            resetRequest
        )
    }

    private fun getStartOfDay(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun getEndOfDay(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        return calendar.timeInMillis
    }

    override fun getTodayEntries(): Flow<List<NutritionEntry>> {
        return nutritionDao.getTodayNutrition(getStartOfDay(), getEndOfDay()).map { entities ->
            entities.map { entity ->
                NutritionEntry(
                    id = entity.id,
                    mealType = try { MealType.valueOf(entity.mealType) } catch (e: Exception) { MealType.BREAKFAST },
                    foodName = entity.foodName,
                    calories = entity.calories,
                    proteinG = entity.proteinG,
                    carbsG = entity.carbsG,
                    fatsG = entity.fatsG,
                    fiberG = entity.fiberG,
                    confidence = entity.confidence,
                    estimatedGrams = entity.estimatedGrams,
                    isHomemade = entity.isHomemade,
                    timestamp = entity.timestamp
                )
            }
        }
    }

    override fun getTodayCalories(): Flow<Int> {
        return nutritionDao.getTodayCalories(getStartOfDay(), getEndOfDay()).map { it ?: 0 }
    }

    override suspend fun addEntry(entry: NutritionEntry) {
        nutritionDao.insertNutrition(
            NutritionEntity(
                mealType = entry.mealType.name,
                foodName = entry.foodName,
                calories = entry.calories,
                proteinG = entry.proteinG,
                carbsG = entry.carbsG,
                fatsG = entry.fatsG,
                fiberG = entry.fiberG,
                confidence = entry.confidence,
                estimatedGrams = entry.estimatedGrams,
                isHomemade = entry.isHomemade,
                timestamp = entry.timestamp
            )
        )
        checkStreak()
    }

    override suspend fun updateEntry(entry: NutritionEntry) {
        nutritionDao.insertNutrition(
            NutritionEntity(
                id = entry.id,
                mealType = entry.mealType.name,
                foodName = entry.foodName,
                calories = entry.calories,
                proteinG = entry.proteinG,
                carbsG = entry.carbsG,
                fatsG = entry.fatsG,
                fiberG = entry.fiberG,
                confidence = entry.confidence,
                estimatedGrams = entry.estimatedGrams,
                isHomemade = entry.isHomemade,
                timestamp = entry.timestamp
            )
        )
        checkStreak()
    }

    override suspend fun deleteEntry(entry: NutritionEntry) {
        nutritionDao.deleteNutrition(
            NutritionEntity(
                id = entry.id,
                mealType = entry.mealType.name,
                foodName = entry.foodName,
                calories = entry.calories,
                proteinG = entry.proteinG,
                carbsG = entry.carbsG,
                fatsG = entry.fatsG,
                fiberG = entry.fiberG,
                confidence = entry.confidence,
                estimatedGrams = entry.estimatedGrams,
                isHomemade = entry.isHomemade,
                timestamp = entry.timestamp
            )
        )
        checkStreak()
    }

    override suspend fun deleteAll() {
        nutritionDao.deleteAll()
        checkStreak()
    }

    private suspend fun checkStreak() {
        val totalCals = getTodayCalories().firstOrNull() ?: 0
        healthRepository.get().checkGoalCompletion("nutrition", totalCals.toFloat())
    }
}
