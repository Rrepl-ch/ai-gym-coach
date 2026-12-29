package com.aigymcoach.app.presentation.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aigymcoach.app.core.launcher.AppLauncherIconManager
import com.aigymcoach.app.core.update.AppUpdateInfo
import com.aigymcoach.app.core.update.AppUpdateManager
import com.aigymcoach.app.core.update.UpdateState
import com.aigymcoach.app.core.util.OfflineCoachLines
import com.aigymcoach.app.data.repository.GymCoachRepository
import com.aigymcoach.app.data.repository.PhotoSubmissionResult
import com.aigymcoach.app.domain.model.AppThemeMode
import com.aigymcoach.app.domain.model.AthleteState
import com.aigymcoach.app.domain.model.CalibrationResultInput
import com.aigymcoach.app.domain.model.CalibrationTestItem
import com.aigymcoach.app.domain.model.CoachEmotion
import com.aigymcoach.app.domain.model.ExerciseInfo
import com.aigymcoach.app.domain.model.ExerciseLogEntry
import com.aigymcoach.app.domain.model.LlmConnectionStatus
import com.aigymcoach.app.domain.model.LlmSettings
import com.aigymcoach.app.domain.model.PhotoCheckIn
import com.aigymcoach.app.domain.model.RankProgress
import com.aigymcoach.app.domain.model.SetLogEntry
import com.aigymcoach.app.domain.model.UserProfile
import com.aigymcoach.app.domain.model.WorkoutLog
import com.aigymcoach.app.domain.model.WorkoutPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class ActiveWorkoutState(
    val plan: WorkoutPlan,
    val startedAtMillis: Long,
    val exerciseLogs: List<ExerciseLogEntry>,
    val restSecondsRemaining: Int = 0,
    val restTimerActive: Boolean = false,
)

data class CoachBubbleState(
    val emotion: CoachEmotion = CoachEmotion.IDLE,
    val message: String = "",
    val expanded: Boolean = true,
)

data class MainUiState(
    val themeMode: AppThemeMode = AppThemeMode.BRUTAL_GYM,
    val profile: UserProfile = UserProfile(),
    val athleteState: AthleteState = AthleteState(),
    val rankProgress: RankProgress = RankProgress(),
    val workoutPlans: List<WorkoutPlan> = emptyList(),
    val workoutLogs: List<WorkoutLog> = emptyList(),
    val photoCheckIns: List<PhotoCheckIn> = emptyList(),
    val exercises: List<ExerciseInfo> = emptyList(),
    val llmSettings: LlmSettings = LlmSettings(),
    val pendingSyncCount: Int = 0,
    val isReady: Boolean = false,
    val todayIso: String = LocalDate.now().toString(),
) {
    val todayPlan: WorkoutPlan?
        get() {
            val today = todayIso
            return workoutPlans.firstOrNull { it.dateIso == today && !it.isCompleted }
        }

    val nextUpcomingPlan: WorkoutPlan?
        get() {
            val today = todayIso
            return workoutPlans.firstOrNull { it.dateIso >= today && !it.isCompleted }
        }
}

class MainViewModel(
    private val repository: GymCoachRepository,
    private val iconManager: AppLauncherIconManager,
    private val updateManager: AppUpdateManager,
) : ViewModel() {

    val updateState: StateFlow<UpdateState> = updateManager.state

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _todayIso = MutableStateFlow(LocalDate.now().toString())

    private val _connectionStatus = MutableStateFlow<LlmConnectionStatus>(LlmConnectionStatus.Idle)
    val connectionStatus: StateFlow<LlmConnectionStatus> = _connectionStatus.asStateFlow()

    private val _coachBubble = MutableStateFlow(CoachBubbleState())
    val coachBubble: StateFlow<CoachBubbleState> = _coachBubble.asStateFlow()

    private val _activeWorkout = MutableStateFlow<ActiveWorkoutState?>(null)
    private val activeWorkoutJson = Json { ignoreUnknownKeys = true }
    val activeWorkout: StateFlow<ActiveWorkoutState?> = _activeWorkout.asStateFlow()

    private val _calibrationTests = MutableStateFlow<List<CalibrationTestItem>>(emptyList())
    val calibrationTests: StateFlow<List<CalibrationTestItem>> = _calibrationTests.asStateFlow()

    private val _selectedExercise = MutableStateFlow<ExerciseInfo?>(null)
    val selectedExercise: StateFlow<ExerciseInfo?> = _selectedExercise.asStateFlow()

    private val _showCoachDetailDialog = MutableStateFlow(false)
    val showCoachDetailDialog: StateFlow<Boolean> = _showCoachDetailDialog.asStateFlow()

    private val _showPhotoSheet = MutableStateFlow(false)
    val showPhotoSheet: StateFlow<Boolean> = _showPhotoSheet.asStateFlow()

    private val _showFinishSheet = MutableStateFlow(false)
    val showFinishSheet: StateFlow<Boolean> = _showFinishSheet.asStateFlow()

    private val _visionWarning = MutableStateFlow<String?>(null)
    val visionWarning: StateFlow<String?> = _visionWarning.asStateFlow()

    private var restTimerJob: Job? = null

    val uiState: StateFlow<MainUiState> = combine(
        combine(
            repository.themeMode,
            repository.userProfile,
            repository.athleteState,
            repository.rankProgress,
        ) { theme, profile, state, rank ->
            Quad(theme, profile, state, rank)
        },
        combine(
            repository.workoutPlans,
            repository.workoutLogs,
            repository.photoCheckIns,
            repository.exercises,
        ) { plans, logs, photos, exercises ->
            Quad(plans, logs, photos, exercises)
        },
        combine(
            repository.llmSettings,
            repository.pendingSyncCount,
        ) { llm, syncCount ->
            llm to syncCount
        },
        _todayIso,
    ) { core, lists, extra, todayIso ->
        val profile = core.b ?: UserProfile(themeMode = core.a)
        val athlete = core.c ?: AthleteState()
        MainUiState(
            themeMode = core.a,
            profile = profile,
            athleteState = athlete,
            rankProgress = core.d,
            workoutPlans = lists.a,
            workoutLogs = lists.b,
            photoCheckIns = lists.c,
            exercises = lists.d,
            llmSettings = extra.first,
            pendingSyncCount = extra.second,
            isReady = true,
            todayIso = todayIso,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(),
    )

    init {
        viewModelScope.launch {
            while (true) {
                delay(60_000)
                _todayIso.value = LocalDate.now().toString()
            }
        }

        viewModelScope.launch {
            updateState.collect { state ->
                if (state is UpdateState.Error) {
                    _events.tryEmit(state.message)
                }
            }
        }

        viewModelScope.launch {
            repository.initializeDefaults()
            val currentState = uiState.value
            val storedComment = currentState.athleteState.coachLastComment
            val storedEmotion = runCatching {
                CoachEmotion.valueOf(currentState.athleteState.coachLastEmotion)
            }.getOrDefault(CoachEmotion.IDLE)
            if (storedComment.isNotBlank()) {
                _coachBubble.value = CoachBubbleState(storedEmotion, storedComment, expanded = true)
            } else {
                val (em, msg) = OfflineCoachLines.greetingForTrainingDay(currentState.themeMode)
                _coachBubble.value = CoachBubbleState(em, msg, expanded = true)
            }
            // Check GitHub Releases silently on startup
            updateManager.checkForUpdates(silent = true)
        }

        // Keep corner bubble synced with DB coach updates
        viewModelScope.launch {
            repository.athleteState.collect { st ->
                if (st != null && st.coachLastComment.isNotBlank()) {
                    val em = runCatching { CoachEmotion.valueOf(st.coachLastEmotion) }
                        .getOrDefault(CoachEmotion.IDLE)
                    _coachBubble.update { prev ->
                        prev.copy(emotion = em, message = st.coachLastComment)
                    }
                }
            }
        }

        // Restore and persist the active workout across process death
        viewModelScope.launch {
            val saved = repository.loadActiveWorkoutJson()
            if (saved != null) {
                val restored = runCatching {
                    activeWorkoutJson.decodeFromString(ActiveWorkoutState.serializer(), saved)
                }.getOrNull()
                if (restored != null) {
                    _activeWorkout.value = restored.copy(restSecondsRemaining = 0, restTimerActive = false)
                }
            }
        }
        var lastPersisted: ActiveWorkoutState? = null
        viewModelScope.launch {
            _activeWorkout.collect { state ->
                val normalized = state?.copy(restSecondsRemaining = 0, restTimerActive = false)
                if (normalized != lastPersisted) {
                    lastPersisted = normalized
                    val encoded = normalized?.let {
                        runCatching {
                            activeWorkoutJson.encodeToString(ActiveWorkoutState.serializer(), it)
                        }.getOrNull()
                    }
                    repository.saveActiveWorkoutJson(encoded)
                }
            }
        }
    }

    fun toggleCoachBubble() {
        _coachBubble.update { it.copy(expanded = !it.expanded) }
    }

    fun openCoachDetail() {
        _showCoachDetailDialog.value = true
    }

    fun closeCoachDetail() {
        _showCoachDetailDialog.value = false
    }

    fun openPhotoSheet() {
        _showPhotoSheet.value = true
    }

    fun closePhotoSheet() {
        _showPhotoSheet.value = false
    }

    fun dismissVisionWarning() {
        _visionWarning.value = null
    }

    fun openFinishSheet() {
        _showFinishSheet.value = true
    }

    fun closeFinishSheet() {
        _showFinishSheet.value = false
    }

    fun openExerciseMedia(exerciseId: String, fallbackName: String, primary: String, secondary: List<String>) {
        viewModelScope.launch {
            val found = repository.getExerciseById(exerciseId) ?: ExerciseInfo(
                id = exerciseId,
                name = fallbackName,
                primaryMuscle = primary,
                secondaryMuscles = secondary,
                equipment = "Инвентарь зала",
                mediaUrl = "",
            )
            _selectedExercise.value = found
        }
    }

    fun closeExerciseMedia() {
        _selectedExercise.value = null
    }

    fun switchThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.saveThemeMode(mode)
            val profile = uiState.value.profile
            if (profile.deferredIconApply) {
                iconManager.scheduleDeferredApply(mode)
                _events.tryEmit("Иконка и имя обновятся при сворачивании приложения")
            } else {
                val changed = iconManager.applyIcon(mode)
                if (changed) {
                    _events.tryEmit("Иконка и название на рабочем столе обновятся через пару секунд")
                }
            }
        }
    }

    fun setDeferredIconApply(enabled: Boolean) {
        viewModelScope.launch {
            val updated = uiState.value.profile.copy(deferredIconApply = enabled)
            repository.saveUserProfile(updated)
            if (!enabled) {
                iconManager.clearPending()
            }
        }
    }

    fun saveProfile(profile: UserProfile, emitToast: Boolean = true) {
        viewModelScope.launch {
            repository.saveUserProfile(profile)
            if (emitToast) _events.tryEmit("Профиль сохранён")
        }
    }

    fun saveLlmSettings(settings: LlmSettings) {
        viewModelScope.launch {
            repository.saveLlmSettings(settings)
            _events.tryEmit("Настройки нейросети сохранены")
        }
    }

    fun testLlmConnection(settings: LlmSettings) {
        viewModelScope.launch {
            _connectionStatus.value = LlmConnectionStatus.Checking
            val mode = uiState.value.themeMode
            val res = repository.testConnection(settings, mode)
            res.onSuccess { msg ->
                _connectionStatus.value = LlmConnectionStatus.Success(msg)
            }.onFailure { err ->
                _connectionStatus.value = LlmConnectionStatus.Error(
                    err.message ?: "Не удалось подключиться к API",
                )
            }
        }
    }

    fun syncExerciseDatabase() {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.syncExerciseDatabase()
                res.onSuccess { count ->
                    _events.tryEmit("База упражнений обновлена: $count позиций")
                }.onFailure { err ->
                    _events.tryEmit(err.message ?: "Не удалось обновить базу упражнений")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.tryEmit(e.message ?: "Не удалось обновить базу упражнений")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun prepareCalibration(profile: UserProfile) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.saveUserProfile(profile)
                val mode = profile.themeMode
                val (em, thinking) = OfflineCoachLines.thinking(mode)
                _coachBubble.value = CoachBubbleState(em, thinking, expanded = true)
                val (tests, msg) = repository.generateCalibrationTests(profile)
                _calibrationTests.value = tests
                _coachBubble.value = CoachBubbleState(CoachEmotion.MOTIVATE, msg, expanded = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.tryEmit(e.message ?: "Не удалось подготовить тесты")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun skipCalibration(profile: UserProfile, onComplete: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val (emotion, message) = repository.skipCalibrationAndStart(profile)
                _coachBubble.value = CoachBubbleState(emotion, message, expanded = true)
                _events.tryEmit("Тест можно пройти позже в Сегодня или Профиль")
                onComplete()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.tryEmit(e.message ?: "Не удалось пропустить тест")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun submitCalibration(
        profile: UserProfile,
        results: List<CalibrationResultInput>,
        onComplete: () -> Unit,
    ) {
        if (_activeWorkout.value != null) {
            _events.tryEmit("Сначала завершите активную тренировку")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val (em, thinking) = OfflineCoachLines.thinking(profile.themeMode)
                _coachBubble.value = CoachBubbleState(em, thinking, expanded = true)
                val (emotion, message) = repository.completeCalibration(profile, results)
                _coachBubble.value = CoachBubbleState(emotion, message, expanded = true)
                onComplete()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.tryEmit(e.message ?: "Не удалось сохранить результаты теста")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun generateNextMesocycle() {
        if (_activeWorkout.value != null) {
            _events.tryEmit("Сначала завершите активную тренировку")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val (em, thinking) = OfflineCoachLines.thinking(uiState.value.themeMode)
                _coachBubble.value = CoachBubbleState(em, thinking, expanded = true)
                val (emotion, message) = repository.generateNextMesocycle()
                _coachBubble.value = CoachBubbleState(emotion, message, expanded = true)
                _events.tryEmit("Следующий 4-недельный мезоцикл создан")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.tryEmit(e.message ?: "Не удалось создать мезоцикл")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun moveNextWorkoutToToday() {
        viewModelScope.launch {
            try {
                val moved = repository.moveNextWorkoutToToday()
                if (moved != null) {
                    _events.tryEmit("Тренировка перенесена на сегодня")
                } else {
                    _events.tryEmit("Нет запланированных тренировок для переноса")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.tryEmit(e.message ?: "Не удалось перенести тренировку")
            }
        }
    }

    fun refreshRestDayTip() {
        viewModelScope.launch {
            try {
                val (em, msg) = repository.refreshRestDayTip()
                _coachBubble.value = CoachBubbleState(em, msg, expanded = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.tryEmit(e.message ?: "Не удалось обновить совет для дня отдыха")
            }
        }
    }

    // --- Active workout management ---

    fun startWorkout(plan: WorkoutPlan) {
        val initialLogs = plan.exercises.map { ex ->
            val repsDefault = Regex("\\d+").find(ex.targetReps)?.value?.toIntOrNull() ?: 10
            ExerciseLogEntry(
                exerciseId = ex.exerciseId,
                exerciseName = ex.name,
                sets = (1..ex.sets).map { num ->
                    SetLogEntry(
                        setNumber = num,
                        completed = false,
                        actualWeightKg = ex.targetWeightKg,
                        actualReps = repsDefault,
                    )
                },
            )
        }
        _activeWorkout.value = ActiveWorkoutState(
            plan = plan,
            startedAtMillis = System.currentTimeMillis(),
            exerciseLogs = initialLogs,
        )
        val (em, msg) = OfflineCoachLines.greetingForTrainingDay(uiState.value.themeMode)
        _coachBubble.value = CoachBubbleState(em, msg, expanded = true)
    }

    fun cancelWorkout() {
        restTimerJob?.cancel()
        _activeWorkout.value = null
    }

    fun toggleSetComplete(exerciseIndex: Int, setIndex: Int) {
        val current = _activeWorkout.value ?: return
        val ex = current.exerciseLogs.getOrNull(exerciseIndex) ?: return
        val set = ex.sets.getOrNull(setIndex) ?: return
        val newCompleted = !set.completed

        val updatedSets = ex.sets.toMutableList().apply {
            this[setIndex] = set.copy(completed = newCompleted)
        }
        val updatedExercises = current.exerciseLogs.toMutableList().apply {
            this[exerciseIndex] = ex.copy(sets = updatedSets)
        }
        _activeWorkout.value = current.copy(exerciseLogs = updatedExercises)

        if (newCompleted) {
            val restSec = current.plan.exercises.getOrNull(exerciseIndex)?.restSeconds ?: 90
            startRestTimer(restSec)
            val (em, msg) = OfflineCoachLines.setCompleted(uiState.value.themeMode, set.setNumber)
            _coachBubble.value = CoachBubbleState(em, msg, expanded = true)
        }
    }

    fun updateSetValues(exerciseIndex: Int, setIndex: Int, weightKg: Float, reps: Int) {
        val current = _activeWorkout.value ?: return
        val ex = current.exerciseLogs.getOrNull(exerciseIndex) ?: return
        val set = ex.sets.getOrNull(setIndex) ?: return
        val updatedSets = ex.sets.toMutableList().apply {
            this[setIndex] = set.copy(
                actualWeightKg = weightKg.coerceAtLeast(0f),
                actualReps = reps.coerceAtLeast(0),
            )
        }
        val updatedExercises = current.exerciseLogs.toMutableList().apply {
            this[exerciseIndex] = ex.copy(sets = updatedSets)
        }
        _activeWorkout.value = current.copy(exerciseLogs = updatedExercises)
    }

    fun toggleExerciseTag(exerciseIndex: Int, tag: String) {
        val current = _activeWorkout.value ?: return
        val ex = current.exerciseLogs.getOrNull(exerciseIndex) ?: return
        val updatedTags = if (ex.tags.contains(tag)) ex.tags - tag else ex.tags + tag
        val updatedExercises = current.exerciseLogs.toMutableList().apply {
            this[exerciseIndex] = ex.copy(tags = updatedTags)
        }
        _activeWorkout.value = current.copy(exerciseLogs = updatedExercises)
    }

    fun updateExerciseNote(exerciseIndex: Int, note: String) {
        val current = _activeWorkout.value ?: return
        val ex = current.exerciseLogs.getOrNull(exerciseIndex) ?: return
        val updatedExercises = current.exerciseLogs.toMutableList().apply {
            this[exerciseIndex] = ex.copy(customNote = note)
        }
        _activeWorkout.value = current.copy(exerciseLogs = updatedExercises)
    }

    fun startRestTimer(seconds: Int) {
        restTimerJob?.cancel()
        _activeWorkout.update { it?.copy(restSecondsRemaining = seconds, restTimerActive = true) }
        restTimerJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _activeWorkout.update { it?.copy(restSecondsRemaining = remaining, restTimerActive = remaining > 0) }
                if (remaining == 0) {
                    repository.restFeedback()
                }
            }
        }
    }

    fun stopRestTimer() {
        restTimerJob?.cancel()
        _activeWorkout.update { it?.copy(restSecondsRemaining = 0, restTimerActive = false) }
    }

    fun finishActiveWorkout(rpe: Int, wellbeing: Int, comment: String) {
        if (_isBusy.value) return
        val active = _activeWorkout.value ?: return
        viewModelScope.launch {
            _showFinishSheet.value = false
            _isBusy.value = true
            try {
                restTimerJob?.cancel()
                val durationMin = (((System.currentTimeMillis() - active.startedAtMillis) / 60000L).toInt()).coerceAtLeast(1)
                val (em, thinking) = OfflineCoachLines.thinking(uiState.value.themeMode)
                _coachBubble.value = CoachBubbleState(em, thinking, expanded = true)

                val (emotion, feedback) = withContext(Dispatchers.IO) {
                    repository.finishWorkout(
                        plan = active.plan,
                        durationMinutes = durationMin,
                        rpe = rpe,
                        wellbeing = wellbeing,
                        comment = comment,
                        exerciseLogs = active.exerciseLogs,
                    )
                }
                _activeWorkout.value = null
                _coachBubble.value = CoachBubbleState(emotion, feedback, expanded = true)
                _events.tryEmit("Тренировка завершена, опыт начислен")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.tryEmit(e.message ?: "Не удалось завершить тренировку")
            } finally {
                _isBusy.value = false
            }
        }
    }

    // --- Photo check-in ---

    fun submitPhotoCheckIn(uri: Uri, bodyWeightKg: Float?, note: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val (em, thinking) = OfflineCoachLines.thinking(uiState.value.themeMode)
            _coachBubble.value = CoachBubbleState(em, thinking, expanded = true)
            runCatching {
                withContext(Dispatchers.IO) {
                    repository.submitPhotoCheckIn(uri, bodyWeightKg, note)
                }
            }.onSuccess { res ->
                _showPhotoSheet.value = false
                when (res) {
                    is PhotoSubmissionResult.Analyzed -> {
                        _coachBubble.value = CoachBubbleState(res.emotion, res.coachMessage, expanded = true)
                        _events.tryEmit("Фотоотчёт разобран, опыт начислен")
                    }
                    is PhotoSubmissionResult.VisionUnsupported -> {
                        _visionWarning.value = res.warning
                        _coachBubble.value = CoachBubbleState(CoachEmotion.STRICT_OR_WORRIED, res.warning, expanded = true)
                    }
                    is PhotoSubmissionResult.QueuedOffline -> {
                        _coachBubble.value = CoachBubbleState(CoachEmotion.IDLE, res.coachMessage, expanded = true)
                        _events.tryEmit("Фото сохранено локально и встало в очередь")
                    }
                }
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Ошибка сохранения фотоотчёта")
            }
            _isBusy.value = false
        }
    }

    fun deletePhotoCheckIn(checkInId: String) {
        viewModelScope.launch {
            try {
                if (repository.deletePhotoCheckIn(checkInId)) {
                    _events.tryEmit("Фотоотчёт удалён")
                } else {
                    _events.tryEmit("Фотоотчёт не найден")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.tryEmit(e.message ?: "Не удалось удалить фотоотчёт")
            }
        }
    }

    fun syncPendingQueueNow() {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.flushPendingSyncQueue(force = true)
                _events.tryEmit("Очередь синхронизации проверена")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.tryEmit(e.message ?: "Не удалось проверить очередь")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            val result = updateManager.checkForUpdates(silent = false)
            when (result) {
                UpdateState.UpToDate -> _events.tryEmit("Установлена свежая версия")
                else -> Unit
            }
        }
    }

    fun downloadUpdate(info: AppUpdateInfo) {
        viewModelScope.launch {
            updateManager.downloadAndInstall(info)
        }
    }

    fun installUpdate(info: AppUpdateInfo, apkFile: java.io.File) {
        updateManager.triggerInstall(info, apkFile)
    }

    fun dismissUpdateDialog() {
        updateManager.dismiss()
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
