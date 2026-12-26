package com.aigymcoach.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val sex: String,
    val age: Int,
    val heightCm: Int,
    val weightKg: Float,
    val goal: String,
    val experience: String,
    val injuries: String,
    val trainingDaysJson: String,
    val sessionDurationMinutes: Int,
    val themeMode: String,
    val deferredIconApply: Boolean,
    val onboardingCompleted: Boolean,
    val calibrationCompleted: Boolean,
    val updatedAtMillis: Long,
)

@Entity(tableName = "athlete_state")
data class AthleteStateEntity(
    @PrimaryKey val id: Int = 1,
    val calibrationSummary: String,
    val estimatedOneRepMaxJson: String,
    val workingWeightsJson: String,
    val currentMacrocycleMonth: Int,
    val macrocycleTotalMonths: Int,
    val currentMesocycle: Int,
    val currentWeek: Int,
    val currentFormat: String,
    val fatigueIndex: Float,
    val visualNotes: String,
    val behavioralNotesJson: String,
    val trainingCalories: Int,
    val trainingProteinG: Int,
    val trainingFatG: Int,
    val trainingCarbsG: Int,
    val restCalories: Int,
    val restProteinG: Int,
    val restFatG: Int,
    val restCarbsG: Int,
    val coachLastComment: String,
    val coachLastEmotion: String,
    val updatedAtMillis: Long,
)

@Entity(tableName = "rank_progress")
data class RankProgressEntity(
    @PrimaryKey val id: Int = 1,
    val totalXp: Int,
    val completedWorkouts: Int,
    val currentStreak: Int,
    val photoCheckInsCount: Int,
    val strengthGainBonusXp: Int,
    val lastAwardReason: String,
)

@Entity(tableName = "workout_plans")
data class WorkoutPlanEntity(
    @PrimaryKey val id: String,
    val dateIso: String,
    val mesocycleNumber: Int,
    val weekNumber: Int,
    val dayTitle: String,
    val format: String,
    val isDeload: Boolean,
    val isCompleted: Boolean,
    val estimatedMinutes: Int,
    val exercisesJson: String,
)

@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey val id: String,
    val planId: String,
    val dateIso: String,
    val dayTitle: String,
    val format: String,
    val durationMinutes: Int,
    val rpe: Int,
    val wellbeing: Int,
    val comment: String,
    val totalVolumeKg: Float,
    val exercisesJson: String,
    val coachFeedback: String,
    val xpAwarded: Int,
    val syncedWithLlm: Boolean,
    val createdAtMillis: Long,
)

@Entity(tableName = "photo_checkins")
data class PhotoCheckInEntity(
    @PrimaryKey val id: String,
    val localPath: String,
    val dateIso: String,
    val bodyWeightKg: Float?,
    val userNote: String,
    val rankTitle: String,
    val coachComment: String,
    val visualSummary: String,
    val syncedWithLlm: Boolean,
    val createdAtMillis: Long,
)

@Entity(tableName = "exercise_cache")
data class ExerciseCacheEntity(
    @PrimaryKey val id: String,
    val name: String,
    val primaryMuscle: String,
    val secondaryMusclesJson: String,
    val equipment: String,
    val mediaUrl: String,
    val mediaType: String,
    val source: String,
    val cachedAtMillis: Long,
)

@Entity(tableName = "pending_sync")
data class PendingSyncEntity(
    @PrimaryKey val id: String,
    val taskType: String, // "WORKOUT_REPORT" or "PHOTO_CHECKIN"
    val targetId: String,
    val payloadJson: String,
    val attempts: Int = 0,
    val lastError: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)
