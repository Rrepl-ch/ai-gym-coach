package com.aigymcoach.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppThemeMode(
    val displayTitle: String,
    val coachName: String,
    val userAddress: String,
    val launcherLabel: String,
) {
    BRUTAL_GYM(
        displayTitle = "Суровый качок",
        coachName = "Василис",
        userAddress = "салага",
        launcherLabel = "ВАСИЛИС GYM",
    ),
    ANIME_KAWAII(
        displayTitle = "Няшный аниме-стиль",
        coachName = "Юки",
        userAddress = "братик",
        launcherLabel = "ЮКИ-ФИТ",
    ),
}

enum class CoachEmotion(val label: String) {
    IDLE("На связи"),
    MOTIVATE("Заряд"),
    PROUD("Гордость"),
    STRICT_OR_WORRIED("Внимание"),
    THINKING("Анализ"),
}

enum class RankTier(
    val level: Int,
    val title: String,
    val minXp: Int,
) {
    SHRIMPY(1, "Хлюпик", 0),
    NOVICE(2, "Новичок", 600),
    AMATEUR(3, "Любитель", 1800),
    STURDY(4, "Крепыш", 4000),
    ATHLETE(5, "Атлет", 7500),
    HUNK(6, "Качок", 12000),
    BIG_GUY(7, "Здоровяк", 18000);

    companion object {
        fun fromXp(xp: Int): RankTier =
            entries.lastOrNull { xp >= it.minXp } ?: SHRIMPY

        fun fromLevel(level: Int): RankTier =
            entries.firstOrNull { it.level == level } ?: SHRIMPY

        fun nextTier(current: RankTier): RankTier? =
            entries.firstOrNull { it.level == current.level + 1 }
    }
}

@Serializable
enum class UserSex(val label: String) {
    MALE("Мужской"),
    FEMALE("Женский"),
}

@Serializable
enum class UserGoal(val label: String) {
    MASS_GAIN("Набор массы"),
    STRENGTH("Сила"),
    RECOMP("Рекомпозиция"),
    FAT_LOSS("Похудение"),
}

@Serializable
enum class ExperienceLevel(val label: String) {
    BEGINNER("Новичок"),
    INTERMEDIATE("Средний"),
    ADVANCED("Продвинутый"),
}

@Serializable
enum class WorkoutFormat(val label: String) {
    FULL_BODY("Full Body"),
    UPPER_LOWER("Upper/Lower"),
    PUSH_PULL_LEGS("PPL"),
    DELOAD("Deload"),
}

enum class SetNoteTag(val label: String) {
    EASY("Легко"),
    HARD("Тяжело"),
    DID_LESS("Сделал меньше"),
    DID_MORE("Сделал больше"),
    DISCOMFORT("Дискомфорт"),
}

@Serializable
data class KbjuTargets(
    val calories: Int,
    val proteinG: Int,
    val fatG: Int,
    val carbsG: Int,
)

@Serializable
data class UserProfile(
    val id: Int = 1,
    val name: String = "",
    val sex: UserSex = UserSex.MALE,
    val age: Int = 25,
    val heightCm: Int = 178,
    val weightKg: Float = 75f,
    val goal: UserGoal = UserGoal.RECOMP,
    val experience: ExperienceLevel = ExperienceLevel.BEGINNER,
    val injuries: String = "",
    val trainingDays: List<Int> = listOf(1, 3, 5), // ISO 1=Mon .. 7=Sun
    val sessionDurationMinutes: Int = 60,
    val themeMode: AppThemeMode = AppThemeMode.BRUTAL_GYM,
    val deferredIconApply: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val calibrationCompleted: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
data class AthleteState(
    val id: Int = 1,
    val calibrationSummary: String = "",
    val estimatedOneRepMaxKg: Map<String, Float> = emptyMap(),
    val workingWeightsKg: Map<String, Float> = emptyMap(),
    val currentMacrocycleMonth: Int = 1,
    val macrocycleTotalMonths: Int = 4,
    val currentMesocycle: Int = 1,
    val currentWeek: Int = 1,
    val currentFormat: WorkoutFormat = WorkoutFormat.FULL_BODY,
    val fatigueIndex: Float = 0.2f, // 0.0 .. 1.0
    val visualNotes: String = "",
    val behavioralNotes: List<String> = emptyList(),
    val trainingDayKbju: KbjuTargets = KbjuTargets(2450, 155, 70, 295),
    val restDayKbju: KbjuTargets = KbjuTargets(2100, 155, 65, 220),
    val coachLastComment: String = "",
    val coachLastEmotion: String = CoachEmotion.IDLE.name,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

data class RankProgress(
    val id: Int = 1,
    val totalXp: Int = 0,
    val completedWorkouts: Int = 0,
    val currentStreak: Int = 0,
    val photoCheckInsCount: Int = 0,
    val strengthGainBonusXp: Int = 0,
    val lastAwardReason: String = "",
) {
    val currentTier: RankTier get() = RankTier.fromXp(totalXp)
    val nextTier: RankTier? get() = RankTier.nextTier(currentTier)
    val progressToNext: Float
        get() {
            val next = nextTier ?: return 1f
            val span = (next.minXp - currentTier.minXp).coerceAtLeast(1)
            return ((totalXp - currentTier.minXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }
    val xpRemaining: Int
        get() = ((nextTier?.minXp ?: totalXp) - totalXp).coerceAtLeast(0)
}

@Serializable
data class PlannedExercise(
    val exerciseId: String,
    val name: String,
    val primaryMuscle: String,
    val secondaryMuscles: List<String> = emptyList(),
    val sets: Int,
    val targetReps: String,
    val targetWeightKg: Float,
    val restSeconds: Int,
    val isBodyweight: Boolean = false,
)

@Serializable
data class WorkoutPlan(
    val id: String,
    val dateIso: String, // YYYY-MM-DD
    val mesocycleNumber: Int,
    val weekNumber: Int,
    val dayTitle: String,
    val format: WorkoutFormat,
    val isDeload: Boolean = false,
    val isCompleted: Boolean = false,
    val estimatedMinutes: Int = 60,
    val exercises: List<PlannedExercise>,
)

@Serializable
data class SetLogEntry(
    val setNumber: Int,
    val completed: Boolean,
    val actualWeightKg: Float,
    val actualReps: Int,
)

@Serializable
data class ExerciseLogEntry(
    val exerciseId: String,
    val exerciseName: String,
    val sets: List<SetLogEntry>,
    val tags: List<String> = emptyList(),
    val customNote: String = "",
)

@Serializable
data class WorkoutLog(
    val id: String,
    val planId: String,
    val dateIso: String,
    val dayTitle: String,
    val format: WorkoutFormat,
    val durationMinutes: Int,
    val rpe: Int,
    val wellbeing: Int,
    val comment: String,
    val totalVolumeKg: Float,
    val exercises: List<ExerciseLogEntry>,
    val coachFeedback: String = "",
    val xpAwarded: Int = 0,
    val syncedWithLlm: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class PhotoCheckIn(
    val id: String,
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

@Serializable
data class ExerciseInfo(
    val id: String,
    val name: String,
    val primaryMuscle: String,
    val secondaryMuscles: List<String>,
    val equipment: String,
    val mediaUrl: String,
    val mediaType: MediaType = MediaType.GIF,
    val source: String = "builtin",
)

@Serializable
enum class MediaType {
    GIF,
    MP4,
}

@Serializable
data class CalibrationTestItem(
    val id: String,
    val name: String,
    val unit: String,
    val inputLabel: String,
    val isWeightBased: Boolean = false,
)

data class CalibrationResultInput(
    val testId: String,
    val name: String,
    val value: Float,
    val unit: String,
)

data class LlmSettings(
    val baseUrl: String = DEFAULT_OPENROUTER_BASE_URL,
    val apiKey: String = "",
    val modelId: String = DEFAULT_MODEL_ID,
    val visionModelId: String = "",
    val customExerciseApiUrl: String = "",
    val customExerciseApiKey: String = "",
) {
    val effectiveVisionModel: String
        get() = visionModelId.trim().ifEmpty { modelId.trim() }

    companion object {
        const val DEFAULT_OPENROUTER_BASE_URL = "https://openrouter.ai/api/v1"
        const val DEFAULT_MODEL_ID = "google/gemini-2.5-flash"

        val MODEL_PRESETS = listOf(
            "google/gemini-2.5-flash",
            "openai/gpt-4o-mini",
            "anthropic/claude-3.5-haiku",
            "deepseek/deepseek-chat",
        )
    }
}

sealed interface LlmConnectionStatus {
    data object Idle : LlmConnectionStatus
    data object Checking : LlmConnectionStatus
    data class Success(val message: String) : LlmConnectionStatus
    data class Error(val message: String) : LlmConnectionStatus
}
