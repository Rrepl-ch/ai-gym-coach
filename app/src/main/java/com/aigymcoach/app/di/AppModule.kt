package com.aigymcoach.app.di

import androidx.room.Room
import com.aigymcoach.app.core.launcher.AppLauncherIconManager
import com.aigymcoach.app.core.update.AppUpdateManager
import com.aigymcoach.app.data.llm.OpenRouterClient
import com.aigymcoach.app.data.local.AppDatabase
import com.aigymcoach.app.data.local.EntityMappers
import com.aigymcoach.app.data.local.SecureSettingsStore
import com.aigymcoach.app.data.media.DefaultExerciseMediaProvider
import com.aigymcoach.app.data.media.ExerciseMediaProvider
import com.aigymcoach.app.data.repository.GymCoachRepository
import com.aigymcoach.app.presentation.viewmodel.MainViewModel
import kotlinx.serialization.json.Json
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            encodeDefaults = true
            coerceInputValues = true
        }
    }

    single {
        Room.databaseBuilder(
            androidContext(),
            AppDatabase::class.java,
            "ai_gym_coach.db",
        ).build()
    }

    single { get<AppDatabase>().userProfileDao() }
    single { get<AppDatabase>().athleteStateDao() }
    single { get<AppDatabase>().rankProgressDao() }
    single { get<AppDatabase>().workoutPlanDao() }
    single { get<AppDatabase>().workoutLogDao() }
    single { get<AppDatabase>().photoCheckInDao() }
    single { get<AppDatabase>().exerciseCacheDao() }
    single { get<AppDatabase>().pendingSyncDao() }

    single { EntityMappers(get()) }
    single { SecureSettingsStore(androidContext()) }
    single { AppLauncherIconManager(androidContext()) }
    single { AppUpdateManager(androidContext(), get()) }
    single { OpenRouterClient(get()) }
    single<ExerciseMediaProvider> { DefaultExerciseMediaProvider(get(), get(), get()) }

    single {
        GymCoachRepository(
            context = androidContext(),
            profileDao = get(),
            athleteStateDao = get(),
            rankDao = get(),
            planDao = get(),
            logDao = get(),
            photoDao = get(),
            pendingSyncDao = get(),
            settingsStore = get(),
            openRouterClient = get(),
            mediaProvider = get(),
            mappers = get(),
        )
    }

    viewModel { MainViewModel(get(), get(), get()) }
}
