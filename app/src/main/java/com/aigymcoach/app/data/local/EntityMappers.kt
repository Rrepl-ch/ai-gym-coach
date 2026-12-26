package com.aigymcoach.app.data.local

import com.aigymcoach.app.domain.model.AppThemeMode
import com.aigymcoach.app.domain.model.AthleteState
import com.aigymcoach.app.domain.model.ExerciseInfo
import com.aigymcoach.app.domain.model.ExerciseLogEntry
import com.aigymcoach.app.domain.model.ExperienceLevel
import com.aigymcoach.app.domain.model.KbjuTargets
import com.aigymcoach.app.domain.model.MediaType
import com.aigymcoach.app.domain.model.PhotoCheckIn
import com.aigymcoach.app.domain.model.PlannedExercise
import com.aigymcoach.app.domain.model.RankProgress
import com.aigymcoach.app.domain.model.UserGoal
import com.aigymcoach.app.domain.model.UserProfile
import com.aigymcoach.app.domain.model.UserSex
import com.aigymcoach.app.domain.model.WorkoutFormat
import com.aigymcoach.app.domain.model.WorkoutLog
import com.aigymcoach.app.domain.model.WorkoutPlan
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class EntityMappers(private val json: Json) {

    fun toDomain(e: UserProfileEntity): UserProfile = UserProfile(
        id = e.id,
        name = e.name,
        sex = runCatching { UserSex.valueOf(e.sex) }.getOrDefault(UserSex.MALE),
        age = e.age,
        heightCm = e.heightCm,
        weightKg = e.weightKg,
        goal = runCatching { UserGoal.valueOf(e.goal) }.getOrDefault(UserGoal.RECOMP),
        experience = runCatching { ExperienceLevel.valueOf(e.experience) }.getOrDefault(ExperienceLevel.BEGINNER),
        injuries = e.injuries,
        trainingDays = decodeOr(e.trainingDaysJson, listOf(1, 3, 5)),
        sessionDurationMinutes = e.sessionDurationMinutes,
        themeMode = runCatching { AppThemeMode.valueOf(e.themeMode) }.getOrDefault(AppThemeMode.BRUTAL_GYM),
        deferredIconApply = e.deferredIconApply,
        onboardingCompleted = e.onboardingCompleted,
        calibrationCompleted = e.calibrationCompleted,
        updatedAtMillis = e.updatedAtMillis,
    )

    fun toEntity(m: UserProfile): UserProfileEntity = UserProfileEntity(
        id = m.id,
        name = m.name,
        sex = m.sex.name,
        age = m.age,
        heightCm = m.heightCm,
        weightKg = m.weightKg,
        goal = m.goal.name,
        experience = m.experience.name,
        injuries = m.injuries,
        trainingDaysJson = json.encodeToString(m.trainingDays),
        sessionDurationMinutes = m.sessionDurationMinutes,
        themeMode = m.themeMode.name,
        deferredIconApply = m.deferredIconApply,
        onboardingCompleted = m.onboardingCompleted,
        calibrationCompleted = m.calibrationCompleted,
        updatedAtMillis = m.updatedAtMillis,
    )

    fun toDomain(e: AthleteStateEntity): AthleteState = AthleteState(
        id = e.id,
        calibrationSummary = e.calibrationSummary,
        estimatedOneRepMaxKg = decodeOr(e.estimatedOneRepMaxJson, emptyMap()),
        workingWeightsKg = decodeOr(e.workingWeightsJson, emptyMap()),
        currentMacrocycleMonth = e.currentMacrocycleMonth,
        macrocycleTotalMonths = e.macrocycleTotalMonths,
        currentMesocycle = e.currentMesocycle,
        currentWeek = e.currentWeek,
        currentFormat = runCatching { WorkoutFormat.valueOf(e.currentFormat) }.getOrDefault(WorkoutFormat.FULL_BODY),
        fatigueIndex = e.fatigueIndex,
        visualNotes = e.visualNotes,
        behavioralNotes = decodeOr(e.behavioralNotesJson, emptyList()),
        trainingDayKbju = KbjuTargets(e.trainingCalories, e.trainingProteinG, e.trainingFatG, e.trainingCarbsG),
        restDayKbju = KbjuTargets(e.restCalories, e.restProteinG, e.restFatG, e.restCarbsG),
        coachLastComment = e.coachLastComment,
        coachLastEmotion = e.coachLastEmotion,
        updatedAtMillis = e.updatedAtMillis,
    )

    fun toEntity(m: AthleteState): AthleteStateEntity = AthleteStateEntity(
        id = m.id,
        calibrationSummary = m.calibrationSummary,
        estimatedOneRepMaxJson = json.encodeToString(m.estimatedOneRepMaxKg),
        workingWeightsJson = json.encodeToString(m.workingWeightsKg),
        currentMacrocycleMonth = m.currentMacrocycleMonth,
        macrocycleTotalMonths = m.macrocycleTotalMonths,
        currentMesocycle = m.currentMesocycle,
        currentWeek = m.currentWeek,
        currentFormat = m.currentFormat.name,
        fatigueIndex = m.fatigueIndex,
        visualNotes = m.visualNotes,
        behavioralNotesJson = json.encodeToString(m.behavioralNotes),
        trainingCalories = m.trainingDayKbju.calories,
        trainingProteinG = m.trainingDayKbju.proteinG,
        trainingFatG = m.trainingDayKbju.fatG,
        trainingCarbsG = m.trainingDayKbju.carbsG,
        restCalories = m.restDayKbju.calories,
        restProteinG = m.restDayKbju.proteinG,
        restFatG = m.restDayKbju.fatG,
        restCarbsG = m.restDayKbju.carbsG,
        coachLastComment = m.coachLastComment,
        coachLastEmotion = m.coachLastEmotion,
        updatedAtMillis = m.updatedAtMillis,
    )

    fun toDomain(e: RankProgressEntity): RankProgress = RankProgress(
        id = e.id,
        totalXp = e.totalXp,
        completedWorkouts = e.completedWorkouts,
        currentStreak = e.currentStreak,
        photoCheckInsCount = e.photoCheckInsCount,
        strengthGainBonusXp = e.strengthGainBonusXp,
        lastAwardReason = e.lastAwardReason,
    )

    fun toEntity(m: RankProgress): RankProgressEntity = RankProgressEntity(
        id = m.id,
        totalXp = m.totalXp,
        completedWorkouts = m.completedWorkouts,
        currentStreak = m.currentStreak,
        photoCheckInsCount = m.photoCheckInsCount,
        strengthGainBonusXp = m.strengthGainBonusXp,
        lastAwardReason = m.lastAwardReason,
    )

    fun toDomain(e: WorkoutPlanEntity): WorkoutPlan = WorkoutPlan(
        id = e.id,
        dateIso = e.dateIso,
        mesocycleNumber = e.mesocycleNumber,
        weekNumber = e.weekNumber,
        dayTitle = e.dayTitle,
        format = runCatching { WorkoutFormat.valueOf(e.format) }.getOrDefault(WorkoutFormat.FULL_BODY),
        isDeload = e.isDeload,
        isCompleted = e.isCompleted,
        estimatedMinutes = e.estimatedMinutes,
        exercises = decodeOr(e.exercisesJson, emptyList()),
    )

    fun toEntity(m: WorkoutPlan): WorkoutPlanEntity = WorkoutPlanEntity(
        id = m.id,
        dateIso = m.dateIso,
        mesocycleNumber = m.mesocycleNumber,
        weekNumber = m.weekNumber,
        dayTitle = m.dayTitle,
        format = m.format.name,
        isDeload = m.isDeload,
        isCompleted = m.isCompleted,
        estimatedMinutes = m.estimatedMinutes,
        exercisesJson = json.encodeToString(m.exercises),
    )

    fun toDomain(e: WorkoutLogEntity): WorkoutLog = WorkoutLog(
        id = e.id,
        planId = e.planId,
        dateIso = e.dateIso,
        dayTitle = e.dayTitle,
        format = runCatching { WorkoutFormat.valueOf(e.format) }.getOrDefault(WorkoutFormat.FULL_BODY),
        durationMinutes = e.durationMinutes,
        rpe = e.rpe,
        wellbeing = e.wellbeing,
        comment = e.comment,
        totalVolumeKg = e.totalVolumeKg,
        exercises = decodeOr(e.exercisesJson, emptyList()),
        coachFeedback = e.coachFeedback,
        xpAwarded = e.xpAwarded,
        syncedWithLlm = e.syncedWithLlm,
        createdAtMillis = e.createdAtMillis,
    )

    fun toEntity(m: WorkoutLog): WorkoutLogEntity = WorkoutLogEntity(
        id = m.id,
        planId = m.planId,
        dateIso = m.dateIso,
        dayTitle = m.dayTitle,
        format = m.format.name,
        durationMinutes = m.durationMinutes,
        rpe = m.rpe,
        wellbeing = m.wellbeing,
        comment = m.comment,
        totalVolumeKg = m.totalVolumeKg,
        exercisesJson = json.encodeToString(m.exercises),
        coachFeedback = m.coachFeedback,
        xpAwarded = m.xpAwarded,
        syncedWithLlm = m.syncedWithLlm,
        createdAtMillis = m.createdAtMillis,
    )

    fun toDomain(e: PhotoCheckInEntity): PhotoCheckIn = PhotoCheckIn(
        id = e.id,
        localPath = e.localPath,
        dateIso = e.dateIso,
        bodyWeightKg = e.bodyWeightKg,
        userNote = e.userNote,
        rankTitle = e.rankTitle,
        coachComment = e.coachComment,
        visualSummary = e.visualSummary,
        syncedWithLlm = e.syncedWithLlm,
        createdAtMillis = e.createdAtMillis,
    )

    fun toEntity(m: PhotoCheckIn): PhotoCheckInEntity = PhotoCheckInEntity(
        id = m.id,
        localPath = m.localPath,
        dateIso = m.dateIso,
        bodyWeightKg = m.bodyWeightKg,
        userNote = m.userNote,
        rankTitle = m.rankTitle,
        coachComment = m.coachComment,
        visualSummary = m.visualSummary,
        syncedWithLlm = m.syncedWithLlm,
        createdAtMillis = m.createdAtMillis,
    )

    fun toDomain(e: ExerciseCacheEntity): ExerciseInfo = ExerciseInfo(
        id = e.id,
        name = e.name,
        primaryMuscle = e.primaryMuscle,
        secondaryMuscles = decodeOr(e.secondaryMusclesJson, emptyList()),
        equipment = e.equipment,
        mediaUrl = e.mediaUrl,
        mediaType = runCatching { MediaType.valueOf(e.mediaType) }.getOrDefault(MediaType.GIF),
        source = e.source,
    )

    fun toEntity(m: ExerciseInfo, cachedAtMillis: Long = System.currentTimeMillis()): ExerciseCacheEntity =
        ExerciseCacheEntity(
            id = m.id,
            name = m.name,
            primaryMuscle = m.primaryMuscle,
            secondaryMusclesJson = json.encodeToString(m.secondaryMuscles),
            equipment = m.equipment,
            mediaUrl = m.mediaUrl,
            mediaType = m.mediaType.name,
            source = m.source,
            cachedAtMillis = cachedAtMillis,
        )

    private inline fun <reified T> decodeOr(raw: String, fallback: T): T =
        runCatching { json.decodeFromString<T>(raw) }.getOrDefault(fallback)
}
