package com.deepholistics.deepvitals.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.deepholistics.deepvitals.BuildConfig
import com.deepholistics.deepvitals.data.local.DeepVitalsDatabase
import com.deepholistics.deepvitals.data.local.dao.*
import com.deepholistics.deepvitals.data.local.preferences.PreferencesManager
import com.deepholistics.deepvitals.data.remote.api.DeepVitalsApi
import com.deepholistics.deepvitals.data.repository.*
import com.deepholistics.deepvitals.domain.repository.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    @Provides
    @Singleton
    fun provideFirebaseMessaging(): FirebaseMessaging = FirebaseMessaging.getInstance()

    @Provides
    @Singleton
    @Named("anthropic_api_key")
    fun provideAnthropicApiKey(): String = BuildConfig.ANTHROPIC_API_KEY

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://api.anthropic.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideDeepVitalsApi(retrofit: Retrofit): DeepVitalsApi {
        return retrofit.create(DeepVitalsApi::class.java)
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DeepVitalsDatabase {
        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE activity_data ADD COLUMN baselineSteps INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE activity_data ADD COLUMN carryOverSteps INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE activity_data ADD COLUMN lastSensorValue INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE activity_data ADD COLUMN speedSum REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE activity_data ADD COLUMN speedCount INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE nutrition_entries ADD COLUMN confidence TEXT NOT NULL DEFAULT 'low'")
                db.execSQL("ALTER TABLE nutrition_entries ADD COLUMN estimatedGrams REAL NOT NULL DEFAULT 100")
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE nutrition_entries ADD COLUMN isHomemade INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE historical_activity ADD COLUMN slowWalkSteps INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE historical_activity ADD COLUMN normalWalkSteps INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE historical_activity ADD COLUMN briskWalkSteps INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE historical_activity ADD COLUMN runningSteps INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Drop old streaks table and create new one
                db.execSQL("DROP TABLE IF EXISTS streaks")
                db.execSQL("""
                    CREATE TABLE streaks (
                        id INTEGER NOT NULL PRIMARY KEY,
                        hydrationStreak INTEGER NOT NULL DEFAULT 0,
                        stepsStreak INTEGER NOT NULL DEFAULT 0,
                        calorieStreak INTEGER NOT NULL DEFAULT 0,
                        todayHydrationGoalAchieved INTEGER NOT NULL DEFAULT 0,
                        todayStepsGoalAchieved INTEGER NOT NULL DEFAULT 0,
                        todayCalorieGoalAchieved INTEGER NOT NULL DEFAULT 0,
                        lastUpdatedDate TEXT NOT NULL DEFAULT ''
                    )
                """.trimIndent())
                
                // Create user_profile table
                db.execSQL("""
                    CREATE TABLE user_profile (
                        uid TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL DEFAULT '',
                        heightCm REAL NOT NULL DEFAULT 170.0,
                        weightKg REAL NOT NULL DEFAULT 70.0,
                        gender TEXT NOT NULL DEFAULT '',
                        waterTargetMl INTEGER NOT NULL DEFAULT 2000,
                        stepsTarget INTEGER NOT NULL DEFAULT 10000,
                        sleepTargetHours REAL NOT NULL DEFAULT 8.0,
                        calorieTarget INTEGER NOT NULL DEFAULT 2000,
                        healthGoalsJson TEXT NOT NULL DEFAULT '[]'
                    )
                """.trimIndent())
            }
        }

        val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS hydration_history (
                        date TEXT NOT NULL PRIMARY KEY,
                        totalAmountMl INTEGER NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS wellness_reports (
                        id INTEGER NOT NULL PRIMARY KEY,
                        summary TEXT NOT NULL,
                        focusAreas TEXT NOT NULL,
                        weekScore INTEGER NOT NULL,
                        lastUpdated INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE health_scores ADD COLUMN biomarkerScore INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE health_scores DROP COLUMN consistencyScore")
                
                db.execSQL("ALTER TABLE streaks ADD COLUMN healthStreak INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE streaks ADD COLUMN todayHealthGoalAchieved INTEGER NOT NULL DEFAULT 0")
            }
        }

        return Room.databaseBuilder(
            context,
            DeepVitalsDatabase::class.java,
            "deep_vitals_db"
        )
        .addMigrations(MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19)
        .fallbackToDestructiveMigration()
        .build()
    }

    @Provides
    @Singleton
    fun provideHydrationHistoryDao(database: DeepVitalsDatabase) = database.hydrationHistoryDao()

    @Provides
    @Singleton
    fun provideWellnessReportDao(database: DeepVitalsDatabase) = database.wellnessReportDao()

    @Provides
    @Singleton
    fun provideReportChunkDao(database: DeepVitalsDatabase) = database.reportChunkDao()

    @Provides
    @Singleton
    fun provideChatDao(database: DeepVitalsDatabase) = database.chatDao()

    @Provides
    @Singleton
    fun provideNotificationDao(database: DeepVitalsDatabase) = database.notificationDao()

    @Provides
    @Singleton
    fun provideActivityDao(database: DeepVitalsDatabase) = database.activityDao()

    @Provides
    @Singleton
    fun provideHistoricalActivityDao(database: DeepVitalsDatabase) = database.historicalActivityDao()

    @Provides
    @Singleton
    fun provideNutritionDao(database: DeepVitalsDatabase) = database.nutritionDao()

    @Provides
    @Singleton
    fun provideHydrationDao(database: DeepVitalsDatabase) = database.hydrationDao()

    @Provides
    @Singleton
    fun provideHealthScoreDao(database: DeepVitalsDatabase) = database.healthScoreDao()

    @Provides
    @Singleton
    fun provideSleepDao(database: DeepVitalsDatabase) = database.sleepDao()

    @Provides
    @Singleton
    fun provideHistoricalSleepDao(database: DeepVitalsDatabase) = database.historicalSleepDao()

    @Provides
    @Singleton
    fun provideStreakDao(database: DeepVitalsDatabase) = database.streakDao()

    @Provides
    @Singleton
    fun provideHistoricalStreakDao(database: DeepVitalsDatabase) = database.historicalStreakDao()

    @Provides
    @Singleton
    fun provideBiomarkerDao(database: DeepVitalsDatabase) = database.biomarkerDao()

    @Provides
    @Singleton
    fun provideUserProfileDao(database: DeepVitalsDatabase) = database.userProfileDao()

    @Provides
    @Singleton
    fun provideInternalNotificationManager(
        notificationDao: NotificationDao,
        preferencesManager: PreferencesManager
    ): com.deepholistics.deepvitals.utils.InternalNotificationManager = 
        com.deepholistics.deepvitals.utils.InternalNotificationManager(notificationDao, preferencesManager)

    @Provides
    @Singleton
    fun provideAuthRepository(
        auth: FirebaseAuth,
        firestore: FirebaseFirestore
    ): AuthRepository = AuthRepositoryImpl(auth, firestore)

    @Provides
    @Singleton
    fun provideHealthRepository(
        @ApplicationContext context: Context,
        api: DeepVitalsApi,
        @Named("anthropic_api_key") apiKey: String,
        reportChunkDao: ReportChunkDao,
        biomarkerDao: BiomarkerDao,
        sleepDao: SleepDao,
        historicalSleepDao: HistoricalSleepDao,
        streakDao: StreakDao,
        historicalActivityDao: HistoricalActivityDao,
        activityRepository: ActivityRepository,
        nutritionRepository: NutritionRepository,
        hydrationRepository: HydrationRepository,
        preferencesManager: PreferencesManager,
        authRepository: AuthRepository,
        notificationManager: com.deepholistics.deepvitals.utils.InternalNotificationManager,
        hydrationHistoryDao: HydrationHistoryDao,
        wellnessReportDao: WellnessReportDao
    ): HealthRepository = HealthRepositoryImpl(
        context, api, apiKey, reportChunkDao, biomarkerDao, sleepDao,
        historicalSleepDao, streakDao, historicalActivityDao, activityRepository, nutritionRepository,
        hydrationRepository, preferencesManager, authRepository, notificationManager,
        hydrationHistoryDao, wellnessReportDao
    )

    @Provides
    @Singleton
    fun provideActivityRepository(
        activityDao: ActivityDao,
        historicalActivityDao: HistoricalActivityDao
    ): ActivityRepository = ActivityRepositoryImpl(activityDao, historicalActivityDao)

    @Provides
    @Singleton
    fun provideNutritionRepository(
        @ApplicationContext context: Context,
        nutritionDao: NutritionDao,
        healthRepository: dagger.Lazy<HealthRepository>
    ): NutritionRepository = NutritionRepositoryImpl(context, nutritionDao, healthRepository)

    @Provides
    @Singleton
    fun provideHydrationRepository(
        @ApplicationContext context: Context,
        hydrationDao: HydrationDao,
        hydrationHistoryDao: HydrationHistoryDao,
        healthRepository: dagger.Lazy<HealthRepository>
    ): HydrationRepository = HydrationRepositoryImpl(context, hydrationDao, hydrationHistoryDao, healthRepository)
}
