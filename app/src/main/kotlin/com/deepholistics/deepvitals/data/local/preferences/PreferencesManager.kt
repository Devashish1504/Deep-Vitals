package com.deepholistics.deepvitals.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.dataStore

    companion object {
        val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        val NOTIFICATIONS_KEY = booleanPreferencesKey("notifications_enabled")
        val SMART_REMINDERS_KEY = booleanPreferencesKey("smart_reminders_enabled")
        
        val WATER_TARGET_KEY = intPreferencesKey("water_target_ml")
        val STEPS_TARGET_KEY = intPreferencesKey("steps_target")
        val SLEEP_TARGET_KEY = floatPreferencesKey("sleep_target_hours")
        val CALORIE_TARGET_KEY = intPreferencesKey("calorie_target")
        val HEALTH_GOALS_KEY = stringSetPreferencesKey("health_goals")
        
        val USER_HEIGHT_KEY = floatPreferencesKey("user_height_cm")
        val USER_WEIGHT_KEY = floatPreferencesKey("user_weight_kg")
        val USER_GENDER_KEY = stringPreferencesKey("user_gender")
        
        val HYDRATION_GOAL_NOTIFIED_KEY = booleanPreferencesKey("hydration_goal_notified")
        val STEPS_GOAL_NOTIFIED_KEY = booleanPreferencesKey("steps_goal_notified")
        val LAST_REMINDER_TIMESTAMP_KEY = longPreferencesKey("last_reminder_timestamp")
        
        val STEP_BASELINE_KEY = intPreferencesKey("step_baseline")
        val STEP_BASELINE_DATE_KEY = stringPreferencesKey("step_baseline_date")
        val STEP_CARRY_OVER_KEY = intPreferencesKey("step_carry_over")
        
        val SLEEP_SESSION_ACTIVE_KEY = booleanPreferencesKey("is_sleep_session_active")
        val SLEEP_START_TIMESTAMP_KEY = longPreferencesKey("sleep_start_timestamp")
    }

    val isDarkMode: Flow<Boolean> = dataStore.data.catch { emit(emptyPreferences()) }.map { it[DARK_MODE_KEY] ?: true }
    val isNotificationsEnabled: Flow<Boolean> = dataStore.data.catch { emit(emptyPreferences()) }.map { it[NOTIFICATIONS_KEY] ?: true }
    val isSmartRemindersEnabled: Flow<Boolean> = dataStore.data.catch { emit(emptyPreferences()) }.map { it[SMART_REMINDERS_KEY] ?: true }

    val isSleepSessionActive: Flow<Boolean> = dataStore.data.map { it[SLEEP_SESSION_ACTIVE_KEY] ?: false }
    val sleepStartTimestamp: Flow<Long> = dataStore.data.map { it[SLEEP_START_TIMESTAMP_KEY] ?: 0L }

    suspend fun setSleepSessionActive(active: Boolean) {
        dataStore.edit { it[SLEEP_SESSION_ACTIVE_KEY] = active }
    }

    suspend fun setSleepStartTimestamp(timestamp: Long) {
        dataStore.edit { it[SLEEP_START_TIMESTAMP_KEY] = timestamp }
    }

    val hydrationGoalNotified: Flow<Boolean> = dataStore.data.map { it[HYDRATION_GOAL_NOTIFIED_KEY] ?: false }
    val stepsGoalNotified: Flow<Boolean> = dataStore.data.map { it[STEPS_GOAL_NOTIFIED_KEY] ?: false }
    val lastReminderTimestamp: Flow<Long> = dataStore.data.map { it[LAST_REMINDER_TIMESTAMP_KEY] ?: 0L }

    val stepBaseline: Flow<Int> = dataStore.data.map { it[STEP_BASELINE_KEY] ?: -1 }
    val stepBaselineDate: Flow<String> = dataStore.data.map { it[STEP_BASELINE_DATE_KEY] ?: "" }
    val stepCarryOver: Flow<Int> = dataStore.data.map { it[STEP_CARRY_OVER_KEY] ?: 0 }

    suspend fun setStepBaseline(baseline: Int, date: String) {
        dataStore.edit {
            it[STEP_BASELINE_KEY] = baseline
            it[STEP_BASELINE_DATE_KEY] = date
        }
    }

    suspend fun setStepCarryOver(steps: Int) {
        dataStore.edit { it[STEP_CARRY_OVER_KEY] = steps }
    }

    suspend fun setHydrationGoalNotified(notified: Boolean) { dataStore.edit { it[HYDRATION_GOAL_NOTIFIED_KEY] = notified } }
    suspend fun setStepsGoalNotified(notified: Boolean) { dataStore.edit { it[STEPS_GOAL_NOTIFIED_KEY] = notified } }
    suspend fun setLastReminderTimestamp(timestamp: Long) { dataStore.edit { it[LAST_REMINDER_TIMESTAMP_KEY] = timestamp } }

    val waterTarget: Flow<Int> = dataStore.data.catch { emit(emptyPreferences()) }.map { it[WATER_TARGET_KEY] ?: 2000 }
    val stepsTarget: Flow<Int> = dataStore.data.catch { emit(emptyPreferences()) }.map { it[STEPS_TARGET_KEY] ?: 10000 }
    val sleepTarget: Flow<Float> = dataStore.data.catch { emit(emptyPreferences()) }.map { it[SLEEP_TARGET_KEY] ?: 8f }
    val calorieTarget: Flow<Int> = dataStore.data.catch { emit(emptyPreferences()) }.map { it[CALORIE_TARGET_KEY] ?: 2000 }
    val healthGoals: Flow<List<String>> = dataStore.data.catch { emit(emptyPreferences()) }.map { it[HEALTH_GOALS_KEY]?.toList() ?: emptyList() }
    
    val userHeight: Flow<Float> = dataStore.data.catch { emit(emptyPreferences()) }.map { it[USER_HEIGHT_KEY] ?: 170f }
    val userWeight: Flow<Float> = dataStore.data.catch { emit(emptyPreferences()) }.map { it[USER_WEIGHT_KEY] ?: 70f }
    val userGender: Flow<String> = dataStore.data.catch { emit(emptyPreferences()) }.map { it[USER_GENDER_KEY] ?: "" }

    suspend fun setWaterTarget(ml: Int) { dataStore.edit { it[WATER_TARGET_KEY] = ml } }
    suspend fun setStepsTarget(steps: Int) { dataStore.edit { it[STEPS_TARGET_KEY] = steps } }
    suspend fun setSleepTarget(hours: Float) { dataStore.edit { it[SLEEP_TARGET_KEY] = hours } }
    suspend fun setCalorieTarget(kcal: Int) { dataStore.edit { it[CALORIE_TARGET_KEY] = kcal } }
    suspend fun setHealthGoals(goals: List<String>) { dataStore.edit { it[HEALTH_GOALS_KEY] = goals.toSet() } }

    suspend fun setUserProfile(height: Float, weight: Float, gender: String) {
        dataStore.edit {
            it[USER_HEIGHT_KEY] = height
            it[USER_WEIGHT_KEY] = weight
            it[USER_GENDER_KEY] = gender
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { it[DARK_MODE_KEY] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[NOTIFICATIONS_KEY] = enabled }
    }

    suspend fun setSmartRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[SMART_REMINDERS_KEY] = enabled }
    }

    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }
}
