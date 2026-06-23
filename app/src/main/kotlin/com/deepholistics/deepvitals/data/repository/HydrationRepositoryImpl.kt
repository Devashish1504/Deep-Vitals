package com.deepholistics.deepvitals.data.repository

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.deepholistics.deepvitals.data.local.dao.HydrationDao
import com.deepholistics.deepvitals.data.local.dao.HydrationHistoryDao
import com.deepholistics.deepvitals.data.local.entity.HydrationEntity
import com.deepholistics.deepvitals.data.local.entity.HydrationHistoryEntity
import com.deepholistics.deepvitals.domain.model.HydrationEntry
import com.deepholistics.deepvitals.domain.repository.HydrationRepository
import com.deepholistics.deepvitals.domain.repository.HealthRepository
import com.deepholistics.deepvitals.workers.DailyResetWorker
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HydrationRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val hydrationDao: HydrationDao,
    private val hydrationHistoryDao: HydrationHistoryDao,
    private val healthRepository: Lazy<HealthRepository>
) : HydrationRepository {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    init {
        scheduleDailyReset()
    }

    private fun scheduleDailyReset() {
        val delay = calculateDelayToMidnight()
        val resetRequest = PeriodicWorkRequestBuilder<DailyResetWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "DailyHydrationReset",
            ExistingPeriodicWorkPolicy.KEEP,
            resetRequest
        )
    }

    private fun calculateDelayToMidnight(): Long {
        val dueDate = Calendar.getInstance()
        val currentDate = Calendar.getInstance()
        dueDate.set(Calendar.HOUR_OF_DAY, 0)
        dueDate.set(Calendar.MINUTE, 0)
        dueDate.set(Calendar.SECOND, 0)
        dueDate.set(Calendar.MILLISECOND, 0)
        if (dueDate.before(currentDate)) {
            dueDate.add(Calendar.HOUR_OF_DAY, 24)
        }
        return dueDate.timeInMillis - currentDate.timeInMillis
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

    override fun getTodayIntake(): Flow<Int> {
        return hydrationDao.getTodayWaterIntake(getStartOfDay(), getEndOfDay()).map { it ?: 0 }
    }

    override fun getTodayEntries(): Flow<List<HydrationEntry>> {
        return hydrationDao.getTodayHydration(getStartOfDay(), getEndOfDay()).map { entities ->
            entities.map { entity ->
                HydrationEntry(
                    id = entity.id,
                    amountMl = entity.amountMl,
                    timestamp = entity.timestamp
                )
            }
        }
    }

    override suspend fun addWater(amountMl: Int) {
        hydrationDao.insertHydration(
            HydrationEntity(
                amountMl = amountMl,
                timestamp = System.currentTimeMillis()
            )
        )
        // Check goal after adding
        val currentTotal = getTodayIntake().firstOrNull() ?: 0
        healthRepository.get().checkGoalCompletion("hydration", currentTotal.toFloat())
    }

    override suspend fun deleteEntry(entry: HydrationEntry) {
        hydrationDao.deleteHydration(HydrationEntity(id = entry.id, amountMl = entry.amountMl, timestamp = entry.timestamp))
        
        // Re-check goal after deleting
        val currentTotal = getTodayIntake().firstOrNull() ?: 0
        healthRepository.get().checkGoalCompletion("hydration", currentTotal.toFloat())
    }

    override suspend fun deleteAll() {
        hydrationDao.deleteAll()
    }

    override suspend fun archiveTodayHydration() {
        val today = dateFormat.format(Date())
        val start = getStartOfDay()
        val end = getEndOfDay()
        val intake = hydrationDao.getTodayWaterIntakeSync(start, end) ?: 0
        if (intake > 0) {
            hydrationHistoryDao.insertHistory(HydrationHistoryEntity(date = today, totalAmountMl = intake))
        }
    }
}
