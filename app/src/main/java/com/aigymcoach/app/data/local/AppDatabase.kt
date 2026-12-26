package com.aigymcoach.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        AthleteStateEntity::class,
        RankProgressEntity::class,
        WorkoutPlanEntity::class,
        WorkoutLogEntity::class,
        PhotoCheckInEntity::class,
        ExerciseCacheEntity::class,
        PendingSyncEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun athleteStateDao(): AthleteStateDao
    abstract fun rankProgressDao(): RankProgressDao
    abstract fun workoutPlanDao(): WorkoutPlanDao
    abstract fun workoutLogDao(): WorkoutLogDao
    abstract fun photoCheckInDao(): PhotoCheckInDao
    abstract fun exerciseCacheDao(): ExerciseCacheDao
    abstract fun pendingSyncDao(): PendingSyncDao
}
