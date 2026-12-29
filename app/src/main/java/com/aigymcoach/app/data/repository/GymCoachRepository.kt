package com.aigymcoach.app.data.repository

import android.content.Context
import android.net.Uri
import com.aigymcoach.app.core.util.ImageCompressor
import com.aigymcoach.app.core.util.OfflineCoachLines
import com.aigymcoach.app.core.util.RestFeedback
import com.aigymcoach.app.data.llm.CalibrationAnalysisPayload
import com.aigymcoach.app.data.llm.CalibrationPlanPayload
import com.aigymcoach.app.data.llm.ConnectionPingPayload
import com.aigymcoach.app.data.llm.MesocyclePlanPayload
import com.aigymcoach.app.data.llm.OpenRouterClient
import com.aigymcoach.app.data.llm.PhotoCheckInPayload
import com.aigymcoach.app.data.llm.PostWorkoutAdaptationPayload
import com.aigymcoach.app.data.llm.RestDayTipPayload
import com.aigymcoach.app.data.llm.VisionNotSupportedException
import com.aigymcoach.app.data.local.ActiveWorkoutStore
import com.aigymcoach.app.data.local.AthleteStateDao
import com.aigymcoach.app.data.local.EntityMappers
import com.aigymcoach.app.data.local.PendingSyncDao
import com.aigymcoach.app.data.local.PendingSyncEntity
import com.aigymcoach.app.data.local.PhotoCheckInDao
import com.aigymcoach.app.data.local.RankProgressDao
import com.aigymcoach.app.data.local.SecureSettingsStore
import com.aigymcoach.app.data.local.UserProfileDao
import com.aigymcoach.app.data.local.WorkoutLogDao
import com.aigymcoach.app.data.local.WorkoutPlanDao
import com.aigymcoach.app.data.media.ExerciseMediaProvider
import com.aigymcoach.app.data.sync.SyncQueueWorker
import com.aigymcoach.app.domain.model.AppThemeMode
import com.aigymcoach.app.domain.model.AthleteState
import com.aigymcoach.app.domain.model.CalibrationResultInput
import com.aigymcoach.app.domain.model.CalibrationTestItem
import com.aigymcoach.app.domain.model.CoachEmotion
import com.aigymcoach.app.domain.model.ExerciseInfo
import com.aigymcoach.app.domain.model.ExerciseLogEntry
import com.aigymcoach.app.domain.model.ExperienceLevel
import com.aigymcoach.app.domain.model.KbjuTargets
import com.aigymcoach.app.domain.model.LlmSettings
import com.aigymcoach.app.domain.model.PhotoCheckIn
import com.aigymcoach.app.domain.model.PlannedExercise
import com.aigymcoach.app.domain.model.RankProgress
import com.aigymcoach.app.domain.model.RankTier
import com.aigymcoach.app.domain.model.SetNoteTag
import com.aigymcoach.app.domain.model.UserProfile
import com.aigymcoach.app.domain.model.WorkoutFormat
import com.aigymcoach.app.domain.model.WorkoutLog
import com.aigymcoach.app.domain.model.WorkoutPlan
import com.aigymcoach.app.domain.prompt.PromptBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.map
import java.io.File
import java.time.LocalDate
import java.util.UUID

sealed interface PhotoSubmissionResult {
    data class Analyzed(val checkIn: PhotoCheckIn, val coachMessage: String, val emotion: CoachEmotion) : PhotoSubmissionResult
    data class VisionUnsupported(val checkIn: PhotoCheckIn, val warning: String) : PhotoSubmissionResult
    data class QueuedOffline(val checkIn: PhotoCheckIn, val coachMessage: String) : PhotoSubmissionResult
}

class GymCoachRepository(
    private val context: Context,
    private val profileDao: UserProfileDao,
    private val athleteStateDao: AthleteStateDao,
    private val rankDao: RankProgressDao,
    private val planDao: WorkoutPlanDao,
    private val logDao: WorkoutLogDao,
    private val photoDao: PhotoCheckInDao,
    private val pendingSyncDao: PendingSyncDao,
    private val settingsStore: SecureSettingsStore,
    private val openRouterClient: OpenRouterClient,
    private val mediaProvider: ExerciseMediaProvider,
    private val mappers: EntityMappers,
) {

    private val llmSyncMutex = Mutex()
    private val profileWriteMutex = Mutex()
    private val activeWorkoutStore = ActiveWorkoutStore(context)

    val themeMode: Flow<AppThemeMode> = settingsStore.themeModeFlow
    val llmSettings: Flow<LlmSettings> = settingsStore.llmSettingsFlow
    val userProfile: Flow<UserProfile?> = profileDao.observe().map { it?.let(mappers::toDomain) }
    val athleteState: Flow<AthleteState?> = athleteStateDao.observe().map { it?.let(mappers::toDomain) }
    val rankProgress: Flow<RankProgress> = rankDao.observe().map { it?.let(mappers::toDomain) ?: RankProgress() }
    val workoutPlans: Flow<List<WorkoutPlan>> = planDao.observeAll().map { it.map(mappers::toDomain) }
    val workoutLogs: Flow<List<WorkoutLog>> = logDao.observeAll().map { it.map(mappers::toDomain) }
    val photoCheckIns: Flow<List<PhotoCheckIn>> = photoDao.observeAll().map { it.map(mappers::toDomain) }
    val pendingSyncCount: Flow<Int> = pendingSyncDao.observeAll().map { it.size }
    val exercises: Flow<List<ExerciseInfo>> = mediaProvider.observeCatalog()

    suspend fun initializeDefaults() {
        mediaProvider.ensureSeeded()
        if (rankDao.get() == null) {
            rankDao.upsert(mappers.toEntity(RankProgress()))
        }
        if (athleteStateDao.get() == null) {
            val profile = profileDao.get()?.let(mappers::toDomain) ?: UserProfile()
            val (tKbju, rKbju) = OfflineProgramGenerator.computeKbju(profile)
            val (emotion, line) = OfflineCoachLines.greetingForTrainingDay(profile.themeMode)
            athleteStateDao.upsert(
                mappers.toEntity(
                    AthleteState(
                        trainingDayKbju = tKbju,
                        restDayKbju = rKbju,
                        coachLastComment = line,
                        coachLastEmotion = emotion.name,
                    ),
                ),
            )
        }
    }

    suspend fun saveThemeMode(mode: AppThemeMode) {
        profileWriteMutex.withLock {
            settingsStore.saveThemeMode(mode)
            val existing = profileDao.get()?.let(mappers::toDomain) ?: UserProfile()
            profileDao.upsert(mappers.toEntity(existing.copy(themeMode = mode, updatedAtMillis = System.currentTimeMillis())))
        }
        val (emotion, msg) = OfflineCoachLines.themeSwitched(mode)
        updateCoachBubble(emotion, msg)
    }

    suspend fun saveLlmSettings(settings: LlmSettings) {
        settingsStore.saveLlmSettings(settings)
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        profileWriteMutex.withLock {
            val (tKbju, rKbju) = OfflineProgramGenerator.computeKbju(profile)
            profileDao.upsert(mappers.toEntity(profile.copy(updatedAtMillis = System.currentTimeMillis())))
            settingsStore.saveThemeMode(profile.themeMode)
            val state = athleteStateDao.get()?.let(mappers::toDomain) ?: AthleteState()
            athleteStateDao.upsert(
                mappers.toEntity(
                    state.copy(
                        trainingDayKbju = tKbju,
                        restDayKbju = rKbju,
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                ),
            )
        }
    }

    suspend fun getExerciseById(id: String): ExerciseInfo? = mediaProvider.getById(id)

    suspend fun syncExerciseDatabase(): Result<Int> {
        val settings = settingsStore.getLlmSettings()
        return mediaProvider.syncFromRemote(settings.customExerciseApiUrl, settings.customExerciseApiKey)
    }

    suspend fun testConnection(settings: LlmSettings, mode: AppThemeMode): Result<String> = runCatching {
        val response = openRouterClient.requestTypedJson<ConnectionPingPayload>(
            settings = settings,
            systemPrompt = PromptBuilder.connectionPingSystem(mode),
            userPrompt = "Проверка связи. Подтверди готовность к работе.",
            temperature = 0.4,
        ) { payload ->
            require(payload.ok) { "Сервер вернул статус готовности false" }
        }
        response.coachMessage.ifBlank { "Соединение установлено" }
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun generateCalibrationTests(profile: UserProfile): Pair<List<CalibrationTestItem>, String> {
        val settings = settingsStore.getLlmSettings()
        if (settings.apiKey.isBlank()) {
            val line = OfflineCoachLines.greetingForTrainingDay(profile.themeMode).second
            return OfflineProgramGenerator.defaultCalibrationTests() to line
        }
        return runCatching {
            val payload = openRouterClient.requestTypedJson<CalibrationPlanPayload>(
                settings = settings,
                systemPrompt = PromptBuilder.calibrationPlanSystem(profile.themeMode),
                userPrompt = PromptBuilder.calibrationPlanUser(profile),
                temperature = 0.45,
            ) { res ->
                require(res.tests.size in 3..8) { "Некорректное число тестовых упражнений" }
            }
            val items = payload.tests.map {
                CalibrationTestItem(
                    id = it.id,
                    name = it.name,
                    unit = it.unit,
                    inputLabel = it.inputLabel,
                    isWeightBased = it.isWeightBased,
                )
            }
            updateCoachBubble(parseEmotion(payload.emotion), payload.coachMessage)
            items to payload.coachMessage
        }.getOrElse {
            if (it is CancellationException) throw it
            val line = OfflineCoachLines.greetingForTrainingDay(profile.themeMode).second
            OfflineProgramGenerator.defaultCalibrationTests() to line
        }
    }

    suspend fun skipCalibrationAndStart(profile: UserProfile): Pair<CoachEmotion, String> =
        profileWriteMutex.withLock {
            val (trainingKbju, restKbju) = OfflineProgramGenerator.computeKbju(profile)
            val existingPlans = planDao.getAll()
            if (existingPlans.isEmpty()) {
                val starterPlans = OfflineProgramGenerator.generateFourWeekPlan(
                    profile = profile,
                    calibrationResults = emptyList(),
                    mesocycleNumber = 1,
                )
                planDao.upsertAll(starterPlans.map(mappers::toEntity))
            }

            val message = when (profile.themeMode) {
                AppThemeMode.BRUTAL_GYM -> "Добро, салага. Стартовый план Full Body уже открыт. Как будешь готов, пройдёшь тест силы и подгоним веса."
                AppThemeMode.ANIME_KAWAII -> "Конечно, братик! Я пока открыла базовый план Full Body. Когда захочешь, пройдём тест силы и всё настроим точнее."
            }
            val emotion = CoachEmotion.IDLE
            val state = athleteStateDao.get()?.let(mappers::toDomain) ?: AthleteState()
            athleteStateDao.upsert(
                mappers.toEntity(
                    state.copy(
                        trainingDayKbju = trainingKbju,
                        restDayKbju = restKbju,
                        currentFormat = WorkoutFormat.FULL_BODY,
                        coachLastComment = message,
                        coachLastEmotion = emotion.name,
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                ),
            )
            profileDao.upsert(
                mappers.toEntity(
                    profile.copy(
                        onboardingCompleted = true,
                        calibrationCompleted = false,
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                ),
            )
            emotion to message
        }

    suspend fun completeCalibration(
        profile: UserProfile,
        results: List<CalibrationResultInput>,
    ): Pair<CoachEmotion, String> {
        val settings = settingsStore.getLlmSettings()
        val exerciseIndex = mediaProvider.getCompactIndex()
        val offsets = OfflineProgramGenerator.generateTrainingOffsets(profile.trainingDays, weeks = 4)
        val today = LocalDate.now()

        val llmPayload: CalibrationAnalysisPayload? = if (settings.apiKey.isNotBlank()) {
            runCatching {
                openRouterClient.requestTypedJson<CalibrationAnalysisPayload>(
                    settings = settings,
                    systemPrompt = PromptBuilder.calibrationAnalysisSystem(profile.themeMode, profile.experience),
                    userPrompt = PromptBuilder.calibrationAnalysisUser(profile, results, exerciseIndex, offsets),
                    temperature = 0.4,
                ) { res ->
                    require(res.workouts.isNotEmpty()) { "Пустой план тренировок" }
                    require(res.workouts.all { it.exercises.isNotEmpty() }) { "Тренировка без упражнений" }
                    require(res.workouts.all { it.dateOffsetDays >= 0 }) { "Отрицательный сдвиг даты тренировки" }
                }
            }.getOrElse {
                if (it is CancellationException) throw it
                null
            }
        } else {
            null
        }

        val (trainingKbju, restKbju) = if (llmPayload != null) {
            KbjuTargets(
                llmPayload.trainingDayKbju.calories,
                llmPayload.trainingDayKbju.proteinG,
                llmPayload.trainingDayKbju.fatG,
                llmPayload.trainingDayKbju.carbsG,
            ) to KbjuTargets(
                llmPayload.restDayKbju.calories,
                llmPayload.restDayKbju.proteinG,
                llmPayload.restDayKbju.fatG,
                llmPayload.restDayKbju.carbsG,
            )
        } else {
            OfflineProgramGenerator.computeKbju(profile)
        }

        val plannedWorkouts = if (llmPayload != null) {
            llmPayload.workouts.map { w ->
                val format = if (profile.experience == ExperienceLevel.BEGINNER && w.mesocycleNumber == 1 && !w.isDeload) {
                    WorkoutFormat.FULL_BODY
                } else {
                    runCatching { WorkoutFormat.valueOf(w.format.uppercase()) }.getOrDefault(WorkoutFormat.FULL_BODY)
                }
                WorkoutPlan(
                    id = UUID.randomUUID().toString(),
                    dateIso = today.plusDays(w.dateOffsetDays.toLong()).toString(),
                    mesocycleNumber = w.mesocycleNumber.coerceAtLeast(1),
                    weekNumber = w.weekNumber.coerceIn(1, 4),
                    dayTitle = w.dayTitle,
                    format = format,
                    isDeload = w.isDeload,
                    isCompleted = false,
                    estimatedMinutes = w.estimatedMinutes.coerceIn(25, 120),
                    exercises = w.exercises.map { ex ->
                        PlannedExercise(
                            exerciseId = ex.exerciseId,
                            name = ex.name,
                            primaryMuscle = ex.primaryMuscle,
                            secondaryMuscles = ex.secondaryMuscles,
                            sets = ex.sets.coerceIn(1, 8),
                            targetReps = ex.targetReps,
                            targetWeightKg = ex.targetWeightKg.coerceAtLeast(0f),
                            restSeconds = ex.restSeconds.coerceIn(30, 300),
                            isBodyweight = ex.isBodyweight,
                        )
                    },
                )
            }
        } else {
            OfflineProgramGenerator.generateFourWeekPlan(profile, results, mesocycleNumber = 1)
        }

        return profileWriteMutex.withLock {
            planDao.replaceIncomplete(plannedWorkouts.map(mappers::toEntity))

            val emotion = parseEmotion(llmPayload?.emotion ?: CoachEmotion.PROUD.name)
            val message = llmPayload?.coachMessage ?: when (profile.themeMode) {
                AppThemeMode.BRUTAL_GYM -> "Тест принят, салага. Начинаем с базы Full Body на 4 недели, без самодеятельности."
                AppThemeMode.ANIME_KAWAII -> "Братик, тест пройден! Я составила бережную программу Full Body на 4 недели, у нас всё получится!"
            }

            val startingRank = RankTier.fromLevel(llmPayload?.startingRankLevel?.coerceIn(1, 3) ?: 1)
            val currentRank = rankDao.get()?.let(mappers::toDomain) ?: RankProgress()
            val updatedRank = currentRank.copy(
                totalXp = maxOf(currentRank.totalXp, startingRank.minXp),
                lastAwardReason = "Стартовая калибровка",
            )
            rankDao.upsert(mappers.toEntity(updatedRank))

            val updatedState = AthleteState(
                calibrationSummary = llmPayload?.calibrationSummary ?: "Калибровка выполнена локально. Старт с Full Body.",
                estimatedOneRepMaxKg = llmPayload?.estimatedOneRepMaxKg ?: emptyMap(),
                workingWeightsKg = llmPayload?.workingWeightsKg ?: emptyMap(),
                currentMacrocycleMonth = 1,
                macrocycleTotalMonths = llmPayload?.macrocycleTotalMonths?.coerceIn(3, 6) ?: 4,
                currentMesocycle = 1,
                currentWeek = 1,
                currentFormat = WorkoutFormat.FULL_BODY,
                fatigueIndex = 0.15f,
                visualNotes = athleteStateDao.get()?.visualNotes.orEmpty(),
                behavioralNotes = listOf("Программа запущена в формате Full Body"),
                trainingDayKbju = trainingKbju,
                restDayKbju = restKbju,
                coachLastComment = message,
                coachLastEmotion = emotion.name,
                updatedAtMillis = System.currentTimeMillis(),
            )
            athleteStateDao.upsert(mappers.toEntity(updatedState))

            profileDao.upsert(
                mappers.toEntity(
                    profile.copy(
                        onboardingCompleted = true,
                        calibrationCompleted = true,
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                ),
            )
            emotion to message
        }
    }

    suspend fun generateNextMesocycle(): Pair<CoachEmotion, String> {
        val profile = profileDao.get()?.let(mappers::toDomain) ?: return CoachEmotion.IDLE to ""
        val state = athleteStateDao.get()?.let(mappers::toDomain) ?: AthleteState()
        val nextMeso = state.currentMesocycle + 1
        val settings = settingsStore.getLlmSettings()
        val exerciseIndex = mediaProvider.getCompactIndex()
        val offsets = OfflineProgramGenerator.generateTrainingOffsets(profile.trainingDays, weeks = 4)
        val today = LocalDate.now()

        val llmPayload: MesocyclePlanPayload? = if (settings.apiKey.isNotBlank()) {
            runCatching {
                openRouterClient.requestTypedJson<MesocyclePlanPayload>(
                    settings = settings,
                    systemPrompt = PromptBuilder.nextMesocycleSystem(
                        profile.themeMode,
                        nextMeso,
                        profile.experience == ExperienceLevel.BEGINNER,
                    ),
                    userPrompt = PromptBuilder.nextMesocycleUser(profile, state, exerciseIndex, offsets),
                    temperature = 0.45,
                ) { res ->
                    require(res.workouts.isNotEmpty()) { "Пустой мезоцикл" }
                    require(res.workouts.all { it.exercises.isNotEmpty() }) { "Тренировка без упражнений" }
                    require(res.workouts.all { it.dateOffsetDays >= 0 }) { "Отрицательный сдвиг даты тренировки" }
                }
            }.getOrElse {
                if (it is CancellationException) throw it
                null
            }
        } else {
            null
        }

        val nextFormat = if (llmPayload != null) {
            runCatching { WorkoutFormat.valueOf(llmPayload.format.uppercase()) }.getOrDefault(WorkoutFormat.UPPER_LOWER)
        } else {
            if (nextMeso >= 2) WorkoutFormat.UPPER_LOWER else WorkoutFormat.FULL_BODY
        }

        val plans = if (llmPayload != null) {
            llmPayload.workouts.map { w ->
                WorkoutPlan(
                    id = UUID.randomUUID().toString(),
                    dateIso = today.plusDays(w.dateOffsetDays.toLong()).toString(),
                    mesocycleNumber = nextMeso,
                    weekNumber = w.weekNumber.coerceIn(1, 4),
                    dayTitle = w.dayTitle,
                    format = runCatching { WorkoutFormat.valueOf(w.format.uppercase()) }.getOrDefault(nextFormat),
                    isDeload = w.isDeload,
                    isCompleted = false,
                    estimatedMinutes = w.estimatedMinutes.coerceIn(25, 120),
                    exercises = w.exercises.map { ex ->
                        PlannedExercise(
                            exerciseId = ex.exerciseId,
                            name = ex.name,
                            primaryMuscle = ex.primaryMuscle,
                            secondaryMuscles = ex.secondaryMuscles,
                            sets = ex.sets.coerceIn(1, 8),
                            targetReps = ex.targetReps,
                            targetWeightKg = ex.targetWeightKg.coerceAtLeast(0f),
                            restSeconds = ex.restSeconds.coerceIn(30, 300),
                            isBodyweight = ex.isBodyweight,
                        )
                    },
                )
            }
        } else {
            OfflineProgramGenerator.generateFourWeekPlan(
                profile = profile,
                mesocycleNumber = nextMeso,
                startingFormat = nextFormat,
                baseWeights = state.workingWeightsKg,
            )
        }

        planDao.replaceIncomplete(plans.map(mappers::toEntity))

        val msg = llmPayload?.coachMessage ?: when (profile.themeMode) {
            AppThemeMode.BRUTAL_GYM -> "Новый цикл $nextMeso готов, салага. Переходим на новый уровень нагрузки."
            AppThemeMode.ANIME_KAWAII -> "Братик, новый цикл $nextMeso уже готов! Будем расти плавно и с заботой."
        }
        val emotion = parseEmotion(llmPayload?.emotion ?: CoachEmotion.MOTIVATE.name)
        athleteStateDao.upsert(
            mappers.toEntity(
                state.copy(
                    currentMesocycle = nextMeso,
                    currentWeek = 1,
                    currentFormat = nextFormat,
                    currentMacrocycleMonth = ((nextMeso - 1) % state.macrocycleTotalMonths) + 1,
                    coachLastComment = msg,
                    coachLastEmotion = emotion.name,
                    updatedAtMillis = System.currentTimeMillis(),
                ),
            ),
        )
        return emotion to msg
    }

    suspend fun moveNextWorkoutToToday(): WorkoutPlan? {
        val todayStr = LocalDate.now().toString()
        val existingToday = planDao.getByDate(todayStr)?.let(mappers::toDomain)
        if (existingToday != null) return existingToday
        val next = planDao.getNextUpcoming(todayStr)?.let(mappers::toDomain) ?: return null
        val moved = next.copy(dateIso = todayStr)
        planDao.upsert(mappers.toEntity(moved))
        return moved
    }

    suspend fun finishWorkout(
        plan: WorkoutPlan,
        durationMinutes: Int,
        rpe: Int,
        wellbeing: Int,
        comment: String,
        exerciseLogs: List<ExerciseLogEntry>,
    ): Pair<CoachEmotion, String> {
        val profile = profileDao.get()?.let(mappers::toDomain) ?: UserProfile()
        val mode = profile.themeMode
        val totalVolume = exerciseLogs.sumOf { ex ->
            ex.sets.filter { it.completed }.sumOf { (it.actualWeightKg * it.actualReps).toDouble() }
        }.toFloat()

        val logId = UUID.randomUUID().toString()
        val baseXp = 60 + if (exerciseLogs.any { entry ->
            entry.tags.any { tag -> tag == SetNoteTag.DID_MORE.name || tag == SetNoteTag.DID_MORE.label }
        }) 10 else 0
        val log = WorkoutLog(
            id = logId,
            planId = plan.id,
            dateIso = plan.dateIso,
            dayTitle = plan.dayTitle,
            format = plan.format,
            durationMinutes = durationMinutes.coerceAtLeast(1),
            rpe = rpe.coerceIn(1, 10),
            wellbeing = wellbeing.coerceIn(1, 5),
            comment = comment.trim(),
            totalVolumeKg = totalVolume,
            exercises = exerciseLogs,
            xpAwarded = baseXp,
            syncedWithLlm = false,
        )

        // План, лог и XP записываем в одной транзакции DAO. Rank инкрементируется
        // внутри неё, поэтому повторный finish не может начислить опыт дважды.
        planDao.completeWorkout(
            plan = mappers.toEntity(plan.copy(isCompleted = true)),
            log = mappers.toEntity(log),
            xp = baseXp,
            reason = "Тренировка ${plan.dayTitle}",
        )

        // Try online LLM adaptation; queue on failure/offline
        val result = syncWorkoutReportToLlm(logId)
        return result.getOrElse { error ->
            if (error is CancellationException) throw error
            val latestLog = logDao.getById(logId)?.let(mappers::toDomain)
            if (latestLog != null && latestLog.syncedWithLlm) {
                CoachEmotion.IDLE to latestLog.coachFeedback
            } else {
                enqueueSyncTask("WORKOUT_REPORT", logId)
                val (emotion, offlineMsg) = OfflineCoachLines.workoutCompleted(mode, rpe)
                val currentLog = latestLog ?: log
                val hasFreshChanges = latestLog != null && (
                    latestLog.coachFeedback != log.coachFeedback ||
                        latestLog.xpAwarded != log.xpAwarded
                    )
                if (hasFreshChanges) {
                    // LLM или другой синк уже изменил лог — offline fallback его не перезаписывает.
                    CoachEmotion.IDLE to currentLog.coachFeedback
                } else {
                    logDao.upsert(
                        mappers.toEntity(
                            currentLog.copy(
                                coachFeedback = offlineMsg,
                                syncedWithLlm = false,
                            ),
                        ),
                    )
                    updateCoachBubble(emotion, offlineMsg)
                    emotion to offlineMsg
                }
            }
        }
    }

    suspend fun syncWorkoutReportToLlm(logId: String): Result<Pair<CoachEmotion, String>> = runCatching {
        llmSyncMutex.withLock { syncWorkoutReportToLlmLocked(logId) }
    }.onFailure { if (it is CancellationException) throw it }

    private suspend fun syncWorkoutReportToLlmLocked(logId: String): Pair<CoachEmotion, String> {
        val log = logDao.getById(logId)?.let(mappers::toDomain) ?: error("Лог тренировки не найден")
        if (log.syncedWithLlm) return CoachEmotion.IDLE to log.coachFeedback
        val settings = settingsStore.getLlmSettings()
        if (settings.apiKey.isBlank()) error("Нет API-ключа")

        val profile = profileDao.get()?.let(mappers::toDomain) ?: UserProfile()
        val state = athleteStateDao.get()?.let(mappers::toDomain) ?: AthleteState()
        val nextPlan = planDao.getNextUpcoming(log.dateIso)?.let(mappers::toDomain)

        val payload = openRouterClient.requestTypedJson<PostWorkoutAdaptationPayload>(
            settings = settings,
            systemPrompt = PromptBuilder.postWorkoutSystem(profile.themeMode),
            userPrompt = PromptBuilder.postWorkoutUser(state, log, nextPlan),
            temperature = 0.45,
        )

        val emotion = parseEmotion(payload.emotion)
        val bonus = payload.xpBonus.coerceIn(0, 30)
        val updatedNotes = if (payload.behavioralNoteToAdd.isNotBlank()) {
            (state.behavioralNotes + payload.behavioralNoteToAdd.trim()).takeLast(12)
        } else {
            state.behavioralNotes
        }

        val newWorkingWeights = state.workingWeightsKg.toMutableMap().apply {
            putAll(payload.workingWeightUpdatesKg)
        }

        val newTrainKbju = payload.updatedTrainingKbju?.let {
            KbjuTargets(it.calories, it.proteinG, it.fatG, it.carbsG)
        } ?: state.trainingDayKbju
        val newRestKbju = payload.updatedRestKbju?.let {
            KbjuTargets(it.calories, it.proteinG, it.fatG, it.carbsG)
        } ?: state.restDayKbju

        val updatedState = state.copy(
            fatigueIndex = payload.fatigueIndex.coerceIn(0f, 1f),
            workingWeightsKg = newWorkingWeights,
            behavioralNotes = updatedNotes,
            trainingDayKbju = newTrainKbju,
            restDayKbju = newRestKbju,
            coachLastComment = payload.coachMessage,
            coachLastEmotion = emotion.name,
            updatedAtMillis = System.currentTimeMillis(),
        )

        // Apply adjustments to the upcoming workout plan
        val adjustedPlan = if (nextPlan != null && payload.nextWorkoutAdjustments.isNotEmpty()) {
            val mapAdj = payload.nextWorkoutAdjustments.associateBy { it.exerciseId }
            val updatedExercises = nextPlan.exercises.map { ex ->
                val adj = mapAdj[ex.exerciseId] ?: return@map ex
                ex.copy(
                    targetWeightKg = adj.newTargetWeightKg.coerceAtLeast(0f),
                    sets = adj.newSets?.coerceIn(1, 8) ?: ex.sets,
                    targetReps = adj.newTargetReps?.ifBlank { ex.targetReps } ?: ex.targetReps,
                )
            }
            nextPlan.copy(exercises = updatedExercises)
        } else {
            null
        }

        // Log, rank, state и plan применяем одной транзакцией. Условное обновление
        // лога защищает от повторного bonus и от перезаписи свежих изменений.
        planDao.applyWorkoutLlmAdaptation(
            logId = logId,
            expectedCoachFeedback = log.coachFeedback,
            expectedXpAwarded = log.xpAwarded,
            coachFeedback = payload.coachMessage,
            xpBonus = bonus,
            state = mappers.toEntity(updatedState),
            adjustedPlan = adjustedPlan?.let { mappers.toEntity(it) },
            rankReason = "Бонус прогресса от тренера",
        )

        return emotion to payload.coachMessage
    }

    suspend fun submitPhotoCheckIn(
        sourceUri: Uri,
        bodyWeightKg: Float?,
        userNote: String,
    ): PhotoSubmissionResult {
        val profile = profileDao.get()?.let(mappers::toDomain) ?: UserProfile()
        val rank = rankDao.get()?.let(mappers::toDomain) ?: RankProgress()
        val savedFile = try {
            ImageCompressor.saveAndCompressFromUri(context, sourceUri)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw IllegalStateException("Не удалось обработать фото. Проверь файл и попробуй снова.", e)
        }
        val checkInId = UUID.randomUUID().toString()
        val offlineLine = OfflineCoachLines.photoSavedOffline(profile.themeMode).second

        val initial = PhotoCheckIn(
            id = checkInId,
            localPath = savedFile.absolutePath,
            dateIso = LocalDate.now().toString(),
            bodyWeightKg = bodyWeightKg,
            userNote = userNote.trim(),
            rankTitle = rank.currentTier.title,
            coachComment = offlineLine,
            visualSummary = "",
            syncedWithLlm = false,
            createdAtMillis = System.currentTimeMillis(),
        )
        photoDao.upsert(mappers.toEntity(initial))

        // Award photo check-in XP transparently
        rankDao.upsert(
            mappers.toEntity(
                rank.copy(
                    totalXp = rank.totalXp + 20,
                    photoCheckInsCount = rank.photoCheckInsCount + 1,
                    lastAwardReason = "Фотоотчёт тренеру",
                ),
            ),
        )

        val settings = settingsStore.getLlmSettings()
        if (settings.apiKey.isBlank()) {
            enqueueSyncTask("PHOTO_CHECKIN", checkInId)
            updateCoachBubble(CoachEmotion.IDLE, offlineLine)
            return PhotoSubmissionResult.QueuedOffline(initial, offlineLine)
        }

        return try {
            val analyzed = syncPhotoCheckInToLlm(checkInId).getOrThrow()
            PhotoSubmissionResult.Analyzed(analyzed.first, analyzed.second, analyzed.third)
        } catch (e: CancellationException) {
            throw e
        } catch (e: VisionNotSupportedException) {
            val warning = "Выбранная модель не поддерживает изображения. Укажи Vision-модель в настройках. Фото сохранено в приложении."
            photoDao.upsert(mappers.toEntity(initial.copy(coachComment = warning)))
            enqueueSyncTask("PHOTO_CHECKIN", checkInId)
            updateCoachBubble(CoachEmotion.STRICT_OR_WORRIED, warning)
            PhotoSubmissionResult.VisionUnsupported(initial.copy(coachComment = warning), warning)
        } catch (_: Throwable) {
            enqueueSyncTask("PHOTO_CHECKIN", checkInId)
            updateCoachBubble(CoachEmotion.IDLE, offlineLine)
            PhotoSubmissionResult.QueuedOffline(initial, offlineLine)
        }
    }

    suspend fun deletePhotoCheckIn(checkInId: String): Boolean = llmSyncMutex.withLock {
        val checkIn = photoDao.getById(checkInId) ?: return@withLock false
        val file = File(checkIn.localPath)
        val fileDeleted = file.delete()
        if (!fileDeleted && file.exists()) return@withLock false
        photoDao.deleteById(checkInId)
        pendingSyncDao.deleteById("PHOTO_CHECKIN_$checkInId")
        true
    }

    suspend fun syncPhotoCheckInToLlm(checkInId: String): Result<Triple<PhotoCheckIn, String, CoachEmotion>> =
        runCatching {
            llmSyncMutex.withLock { syncPhotoCheckInToLlmLocked(checkInId) }.getOrThrow()
        }.onFailure { if (it is CancellationException) throw it }

    private suspend fun syncPhotoCheckInToLlmLocked(checkInId: String): Result<Triple<PhotoCheckIn, String, CoachEmotion>> =
        runCatching {
            val checkIn = photoDao.getById(checkInId)?.let(mappers::toDomain)
                ?: error("Фотоотчёт не найден")
            if (checkIn.syncedWithLlm) return@runCatching Triple(checkIn, checkIn.coachComment, CoachEmotion.IDLE)
            val settings = settingsStore.getLlmSettings()
            if (settings.apiKey.isBlank()) error("Нет API-ключа")

            val file = File(checkIn.localPath)
            val dataUrl = ImageCompressor.encodeFileToDataUrl(file)
            val profile = profileDao.get()?.let(mappers::toDomain) ?: UserProfile()
            val state = athleteStateDao.get()?.let(mappers::toDomain) ?: AthleteState()

            val payload = openRouterClient.requestTypedJson<PhotoCheckInPayload>(
                settings = settings,
                systemPrompt = PromptBuilder.photoCheckInSystem(profile.themeMode),
                userPrompt = PromptBuilder.photoCheckInUser(profile, state, checkIn.bodyWeightKg, checkIn.userNote),
                imageDataUrl = dataUrl,
                temperature = 0.45,
            )

            val emotion = parseEmotion(payload.emotion)
            val updated = checkIn.copy(
                coachComment = payload.coachMessage,
                visualSummary = payload.objectiveVisualNote,
            )
            photoDao.upsert(mappers.toEntity(updated))

            val newNotes = if (payload.trainingFocusAdjustment.isNotBlank()) {
                (state.behavioralNotes + payload.trainingFocusAdjustment.trim()).takeLast(12)
            } else {
                state.behavioralNotes
            }
            val newTrainKbju = payload.updatedTrainingKbju?.let {
                KbjuTargets(it.calories, it.proteinG, it.fatG, it.carbsG)
            } ?: state.trainingDayKbju
            val newRestKbju = payload.updatedRestKbju?.let {
                KbjuTargets(it.calories, it.proteinG, it.fatG, it.carbsG)
            } ?: state.restDayKbju

            athleteStateDao.upsert(
                mappers.toEntity(
                    state.copy(
                        visualNotes = payload.objectiveVisualNote,
                        behavioralNotes = newNotes,
                        trainingDayKbju = newTrainKbju,
                        restDayKbju = newRestKbju,
                        coachLastComment = payload.coachMessage,
                        coachLastEmotion = emotion.name,
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                ),
            )
            // Фото и состояние успешно применены — теперь помечаем фотоотчёт как синхронизированный.
            val synced = updated.copy(syncedWithLlm = true)
            photoDao.upsert(mappers.toEntity(synced))
            Triple(synced, payload.coachMessage, emotion)
        }

    suspend fun refreshRestDayTip(): Pair<CoachEmotion, String> {
        val profile = profileDao.get()?.let(mappers::toDomain) ?: UserProfile()
        val state = athleteStateDao.get()?.let(mappers::toDomain) ?: AthleteState()
        val settings = settingsStore.getLlmSettings()
        if (settings.apiKey.isBlank()) {
            val fallback = OfflineCoachLines.greetingForRestDay(profile.themeMode)
            updateCoachBubble(fallback.first, fallback.second)
            return fallback
        }
        val nextPlan = planDao.getNextUpcoming(LocalDate.now().toString())?.let(mappers::toDomain)
        return runCatching {
            val payload = openRouterClient.requestTypedJson<RestDayTipPayload>(
                settings = settings,
                systemPrompt = PromptBuilder.restDayTipSystem(profile.themeMode),
                userPrompt = PromptBuilder.restDayTipUser(state, nextPlan?.dayTitle),
                temperature = 0.65,
            )
            val pair = parseEmotion(payload.emotion) to payload.coachMessage
            updateCoachBubble(pair.first, pair.second)
            pair
        }.getOrElse {
            OfflineCoachLines.greetingForRestDay(profile.themeMode)
        }
    }

    suspend fun updateCoachBubble(emotion: CoachEmotion, message: String) {
        val state = athleteStateDao.get()?.let(mappers::toDomain) ?: AthleteState()
        athleteStateDao.upsert(
            mappers.toEntity(
                state.copy(
                    coachLastComment = message,
                    coachLastEmotion = emotion.name,
                    updatedAtMillis = System.currentTimeMillis(),
                ),
            ),
        )
    }

    suspend fun flushPendingSyncQueue(force: Boolean = false) {
        val tasks = pendingSyncDao.getAll()
        for (task in tasks) {
            val exhausted = task.attempts >= 5
            if (exhausted && !force) continue // dead-letter: worker не ретраим бесконечно
            val taskToProcess = if (exhausted) {
                // Ручной force перезапускает исчерпанные задачи с нулевого attempt.
                val resetTask = task.copy(attempts = 0, lastError = "")
                pendingSyncDao.upsert(resetTask)
                resetTask
            } else {
                task
            }
            val result = when (taskToProcess.taskType) {
                "WORKOUT_REPORT" -> syncWorkoutReportToLlm(taskToProcess.targetId)
                "PHOTO_CHECKIN" -> syncPhotoCheckInToLlm(taskToProcess.targetId)
                else -> Result.failure(IllegalStateException("Неизвестный тип задачи"))
            }
            if (result.isSuccess) {
                pendingSyncDao.deleteById(taskToProcess.id)
            } else {
                pendingSyncDao.upsert(
                    taskToProcess.copy(
                        attempts = taskToProcess.attempts + 1,
                        lastError = result.exceptionOrNull()?.message.orEmpty().take(120),
                    ),
                )
            }
        }
    }

    fun restFeedback() {
        RestFeedback(context).feedback()
    }

    suspend fun saveActiveWorkoutJson(json: String?) {
        activeWorkoutStore.save(json)
    }

    suspend fun loadActiveWorkoutJson(): String? = activeWorkoutStore.load()

    private suspend fun enqueueSyncTask(taskType: String, targetId: String) {
        pendingSyncDao.upsert(
            PendingSyncEntity(
                id = "${taskType}_$targetId",
                taskType = taskType,
                targetId = targetId,
                payloadJson = "{}",
            ),
        )
        SyncQueueWorker.enqueue(context)
    }

    private fun parseEmotion(raw: String): CoachEmotion =
        runCatching { CoachEmotion.valueOf(raw.trim().uppercase()) }.getOrDefault(CoachEmotion.IDLE)
}
