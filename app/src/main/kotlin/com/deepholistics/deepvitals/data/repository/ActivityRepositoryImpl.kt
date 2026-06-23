package com.deepholistics.deepvitals.data.repository

import com.deepholistics.deepvitals.data.local.dao.ActivityDao
import com.deepholistics.deepvitals.data.local.dao.HistoricalActivityDao
import com.deepholistics.deepvitals.data.local.entity.HistoricalActivityEntity
import com.deepholistics.deepvitals.domain.model.ActivityData
import com.deepholistics.deepvitals.domain.repository.ActivityRepository
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActivityRepositoryImpl @Inject constructor(
    private val activityDao: ActivityDao,
    private val historicalActivityDao: HistoricalActivityDao
) : ActivityRepository {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    override fun getTodayActivity(): Flow<ActivityData?> {
        val today = dateFormat.format(Date())
        return activityDao.getActivityByDate(today).map { it?.toDomain() }
    }

    override fun getWeeklyActivity(): Flow<List<ActivityData>> {
        return historicalActivityDao.getLast7Days().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getMonthlyActivity(): Flow<List<ActivityData>> {
        return historicalActivityDao.getLast30Days().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getCurrentWeekToDate(): Flow<List<ActivityData>> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        
        val startStr = dateFormat.format(calendar.time)
        return historicalActivityDao.getActivityAfter(startStr).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun getCurrentMonthToDate(): Flow<List<ActivityData>> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        
        val startStr = dateFormat.format(calendar.time)
        return historicalActivityDao.getActivityAfter(startStr).map { list ->
            list.map { it.toDomain() }
        }
    }

    @Transaction
    override suspend fun archiveTodayActivity() {
        val today = dateFormat.format(Date())
        archiveActivityBefore(today)
    }

    @Transaction
    override suspend fun archiveActivityBefore(date: String) {
        val allActivity = activityDao.getAllActivitySync()
        
        allActivity.forEach { data ->
            // Only archive if there's actual data and it's before the specified date
            if (data.totalSteps > 0 && data.date < date) {
                val historical = HistoricalActivityEntity(
                    date = data.date,
                    totalSteps = data.totalSteps,
                    slowWalkSteps = data.slowWalkSteps,
                    normalWalkSteps = data.normalWalkSteps,
                    briskWalkSteps = data.briskWalkSteps,
                    runningSteps = data.runningSteps,
                    distanceMeters = data.distanceMeters,
                    activeMinutes = data.activeMinutes,
                    briskWalkMinutes = data.briskWalkMinutes,
                    caloriesBurned = data.caloriesBurned,
                    averageSpeedKmh = data.averageSpeedKmh,
                    sedentaryMinutes = data.sedentaryMinutes,
                    timestamp = data.timestamp
                )
                historicalActivityDao.insertHistorical(historical)
            }
        }
        
        activityDao.deleteActivityBefore(date)
    }

    override suspend fun updateSteps(steps: Int) {
        // Not used with StepTrackingService, as it manages its own updates
    }

    override suspend fun deleteAll() {
        activityDao.deleteAll()
        // In a real app we might also clear historicalActivityDao here
    }

    private fun com.deepholistics.deepvitals.data.local.entity.ActivityEntity.toDomain() = ActivityData(
        date = date,
        totalSteps = totalSteps,
        slowWalkSteps = slowWalkSteps,
        normalWalkSteps = normalWalkSteps,
        briskWalkSteps = briskWalkSteps,
        runningSteps = runningSteps,
        distanceKm = distanceMeters / 1000f,
        activeMinutes = activeMinutes,
        briskWalkMinutes = briskWalkMinutes,
        caloriesBurned = caloriesBurned.toInt(),
        averageSpeedKmh = averageSpeedKmh,
        sedentaryMinutes = sedentaryMinutes,
        timestamp = timestamp
    )

    private fun HistoricalActivityEntity.toDomain() = ActivityData(
        date = date,
        totalSteps = totalSteps,
        slowWalkSteps = slowWalkSteps,
        normalWalkSteps = normalWalkSteps,
        briskWalkSteps = briskWalkSteps,
        runningSteps = runningSteps,
        distanceKm = distanceMeters / 1000f,
        activeMinutes = activeMinutes,
        briskWalkMinutes = briskWalkMinutes,
        caloriesBurned = caloriesBurned.toInt(),
        averageSpeedKmh = averageSpeedKmh,
        sedentaryMinutes = sedentaryMinutes,
        timestamp = timestamp
    )
}
