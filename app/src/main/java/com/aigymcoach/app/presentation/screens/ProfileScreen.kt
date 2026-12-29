package com.aigymcoach.app.presentation.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.aigymcoach.app.BuildConfig
import com.aigymcoach.app.core.update.UpdateState
import com.aigymcoach.app.core.util.WorkoutCsvExporter
import com.aigymcoach.app.domain.model.AppThemeMode
import com.aigymcoach.app.domain.model.LlmConnectionStatus
import com.aigymcoach.app.domain.model.LlmSettings
import com.aigymcoach.app.domain.model.RankTier
import com.aigymcoach.app.domain.model.UserGoal
import com.aigymcoach.app.domain.model.UserProfile
import com.aigymcoach.app.presentation.components.CoachBadge
import com.aigymcoach.app.presentation.components.CoachCard
import com.aigymcoach.app.presentation.components.CoachPrimaryButton
import com.aigymcoach.app.presentation.components.CoachSecondaryButton
import com.aigymcoach.app.presentation.components.CompactRankBar
import com.aigymcoach.app.presentation.components.ScreenBottomPadding
import com.aigymcoach.app.presentation.theme.CoachTheme
import com.aigymcoach.app.presentation.viewmodel.MainUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PROFILE_WEEK_DAYS = listOf(1 to "Пн", 2 to "Вт", 3 to "Ср", 4 to "Чт", 5 to "Пт", 6 to "Сб", 7 to "Вс")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    state: MainUiState,
    connectionStatus: LlmConnectionStatus,
    updateState: UpdateState,
    isBusy: Boolean,
    onSwitchTheme: (AppThemeMode) -> Unit,
    onSetDeferredIcon: (Boolean) -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onSaveLlmSettings: (LlmSettings) -> Unit,
    onTestConnection: (LlmSettings) -> Unit,
    onSyncExercises: () -> Unit,
    onRecalibrate: () -> Unit,
    onSyncQueueNow: () -> Unit,
    onCheckUpdates: () -> Unit,
) {
    val c = CoachTheme.colors
    val context = LocalContext.current
    val exportScope = rememberCoroutineScope()
    var exportError by remember { mutableStateOf<String?>(null) }
    var showLlmDialog by remember { mutableStateOf(false) }
    var showAiMemoryDialog by remember { mutableStateOf(false) }
    var showProfileEditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 14.dp,
            bottom = ScreenBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Профиль",
                style = MaterialTheme.typography.headlineLarge,
                color = c.textPrimary,
            )
        }

        item {
            CompactRankBar(rankProgress = state.rankProgress)
        }

        // All 7 ranks ladder
        item {
            CoachCard {
                Text("Шкала рангов", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RankTier.entries.forEach { tier ->
                        val unlocked = state.rankProgress.totalXp >= tier.minXp
                        CoachBadge(
                            text = tier.title,
                            highlighted = tier == state.rankProgress.currentTier,
                            colorOverride = if (unlocked && tier != state.rankProgress.currentTier) c.success else null,
                        )
                    }
                }
            }
        }

        // Theme & Launcher Icon switcher
        item {
            CoachCard(accentBorder = true) {
                Text("Стиль и тренер", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Меняет тему, персонажа, манеру речи ИИ, иконку и название на рабочем столе.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val active = state.themeMode == mode
                        FilterChip(
                            selected = active,
                            onClick = { onSwitchTheme(mode) },
                            label = { Text("${mode.coachName}: ${mode.displayTitle}", maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Менять иконку при сворачивании",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = state.profile.deferredIconApply,
                        onCheckedChange = onSetDeferredIcon,
                        colors = SwitchDefaults.colors(checkedTrackColor = c.accent),
                    )
                }
            }
        }

        // Open profile summary & schedule
        item {
            CoachCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Анкета и расписание", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    CoachBadge(text = state.profile.goal.label, highlighted = true)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoachBadge(text = "${state.profile.age} лет")
                    CoachBadge(text = "${state.profile.heightCm} см")
                    CoachBadge(text = "${state.profile.weightKg.toString().removeSuffix(".0")} кг")
                    CoachBadge(text = "${state.profile.sessionDurationMinutes} мин")
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PROFILE_WEEK_DAYS.forEach { (iso, label) ->
                        if (state.profile.trainingDays.contains(iso)) {
                            CoachBadge(text = label, highlighted = true)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CoachSecondaryButton(
                        text = "Изменить анкету",
                        onClick = { showProfileEditDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                    CoachSecondaryButton(
                        text = if (state.profile.calibrationCompleted) "Перекалибровка" else "Тест силы",
                        onClick = onRecalibrate,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // AI Settings & Exercise DB
        item {
            CoachCard {
                Text("Нейросеть и данные", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CoachBadge(
                        text = if (state.llmSettings.apiKey.isNotBlank()) "Ключ задан" else "Нет ключа",
                        colorOverride = if (state.llmSettings.apiKey.isNotBlank()) c.success else c.warning,
                    )
                    CoachBadge(text = "Упражнений: ${state.exercises.size}")
                    if (state.pendingSyncCount > 0) {
                        CoachBadge(text = "Очередь: ${state.pendingSyncCount}", colorOverride = c.warning)
                    }
                }
                Spacer(Modifier.height(12.dp))
                CoachPrimaryButton(
                    text = "Настройки LLM API",
                    onClick = { showLlmDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CoachSecondaryButton(
                        text = if (isBusy) "Загрузка..." else "База упражнений",
                        enabled = !isBusy,
                        onClick = onSyncExercises,
                        modifier = Modifier.weight(1f),
                    )
                    CoachSecondaryButton(
                        text = "Память ИИ",
                        onClick = { showAiMemoryDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (state.pendingSyncCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    CoachSecondaryButton(
                        text = "Отправить очередь сейчас",
                        onClick = onSyncQueueNow,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Workout history export
        item {
            CoachCard {
                Text("История тренировок", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(8.dp))
                CoachSecondaryButton(
                    text = "Экспорт истории (CSV)",
                    enabled = state.workoutLogs.isNotEmpty(),
                    onClick = {
                        exportError = null
                        val workoutLogs = state.workoutLogs
                        exportScope.launch {
                            try {
                                val exportFile = withContext(Dispatchers.IO) {
                                    val timestamp = SimpleDateFormat(
                                        "yyyyMMdd_HHmmss",
                                        Locale.getDefault(),
                                    ).format(Date())
                                    val exportDir = File(context.cacheDir, "exports")
                                    if (!exportDir.isDirectory && !exportDir.mkdirs() && !exportDir.isDirectory) {
                                        throw IOException("Не удалось создать папку экспорта")
                                    }
                                    val file = File(exportDir, "workout_history_$timestamp.csv")
                                    file.writeText(WorkoutCsvExporter.toDetailedCsv(workoutLogs))
                                    file
                                }
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    exportFile,
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(shareIntent, "Поделиться историей"),
                                )
                            } catch (e: IOException) {
                                exportError = "Не удалось экспортировать историю: ${e.message ?: "ошибка записи файла"}"
                            } catch (e: SecurityException) {
                                exportError = "Нет доступа к файлу экспорта: ${e.message ?: "недостаточно разрешений"}"
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                exportError?.let { message ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = message,
                        color = c.danger,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        // GitHub OTA Updates card
        item {
            CoachCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Обновления", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text("Версия ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                    }
                    val badgeText = when (updateState) {
                        UpdateState.Checking -> "Проверка"
                        UpdateState.UpToDate -> "Актуально"
                        is UpdateState.Available -> "Есть v${updateState.info.version}"
                        is UpdateState.Downloading -> "Загрузка"
                        is UpdateState.ReadyToInstall -> "Готово"
                        is UpdateState.NeedsInstallPermission -> "Нужно право"
                        is UpdateState.Error -> "Ошибка"
                        UpdateState.Idle -> "GitHub"
                    }
                    CoachBadge(
                        text = badgeText,
                        highlighted = updateState is UpdateState.Available || updateState is UpdateState.ReadyToInstall,
                    )
                }
                Spacer(Modifier.height(10.dp))
                CoachSecondaryButton(
                    text = if (updateState is UpdateState.Checking) "Проверяем..." else "Проверить обновления",
                    enabled = updateState !is UpdateState.Checking && updateState !is UpdateState.Downloading,
                    onClick = onCheckUpdates,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // About app
        item {
            CoachCard {
                Text(
                    text = "О приложении",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "AI Gym Coach",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Версия ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Тема тренера: ${state.themeMode.coachName} (${state.themeMode.displayTitle})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                )
            }
        }
    }

    if (showLlmDialog) {
        LlmSettingsDialog(
            initial = state.llmSettings,
            connectionStatus = connectionStatus,
            onDismiss = { showLlmDialog = false },
            onSave = {
                onSaveLlmSettings(it)
                showLlmDialog = false
            },
            onTest = onTestConnection,
        )
    }

    if (showAiMemoryDialog) {
        val st = state.athleteState
        AlertDialog(
            onDismissRequest = { showAiMemoryDialog = false },
            containerColor = c.surface,
            shape = c.cardShape,
            title = { Text("Память ИИ", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Калибровка: ${st.calibrationSummary.ifBlank { "нет данных" }}", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
                    Text("Цикл: ${st.currentMesocycle}, неделя ${st.currentWeek}, ${st.currentFormat.label}", color = c.textPrimary, style = MaterialTheme.typography.bodyMedium)
                    Text("Индекс усталости: ${(st.fatigueIndex * 100).toInt()}%", color = c.textPrimary, style = MaterialTheme.typography.bodyMedium)
                    Text("Рабочие веса: ${if (st.workingWeightsKg.isEmpty()) "пока пусто" else st.workingWeightsKg.entries.joinToString { "${it.key}: ${it.value} кг" }}", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
                    Text("Визуальная заметка: ${st.visualNotes.ifBlank { "нет фотоотчётов" }}", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
                    Text("Поведенческие заметки: ${st.behavioralNotes.joinToString("; ").ifBlank { "нет" }}", color = c.textSecondary, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { showAiMemoryDialog = false }) {
                    Text("Закрыть", color = c.accent)
                }
            },
        )
    }

    if (showProfileEditDialog) {
        ProfileEditDialog(
            initial = state.profile,
            onDismiss = { showProfileEditDialog = false },
            onSave = {
                onSaveProfile(it)
                showProfileEditDialog = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LlmSettingsDialog(
    initial: LlmSettings,
    connectionStatus: LlmConnectionStatus,
    onDismiss: () -> Unit,
    onSave: (LlmSettings) -> Unit,
    onTest: (LlmSettings) -> Unit,
) {
    val c = CoachTheme.colors
    var baseUrl by remember { mutableStateOf(initial.baseUrl) }
    var apiKey by remember { mutableStateOf(initial.apiKey) }
    var modelId by remember { mutableStateOf(initial.modelId) }
    var visionModelId by remember { mutableStateOf(initial.visionModelId) }
    var customExerciseUrl by remember { mutableStateOf(initial.customExerciseApiUrl) }
    var customExerciseApiKey by remember { mutableStateOf(initial.customExerciseApiKey) }

    fun current() = LlmSettings(
        baseUrl = baseUrl.trim().ifBlank { LlmSettings.DEFAULT_OPENROUTER_BASE_URL },
        apiKey = apiKey.trim(),
        modelId = modelId.trim().ifBlank { LlmSettings.DEFAULT_MODEL_ID },
        visionModelId = visionModelId.trim(),
        customExerciseApiUrl = customExerciseUrl.trim(),
        customExerciseApiKey = customExerciseApiKey.trim(),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = c.cardShape,
        title = { Text("Настройки LLM API", color = c.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Base URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = c.buttonShape,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = baseUrl.contains("openrouter.ai"),
                        onClick = { baseUrl = LlmSettings.DEFAULT_OPENROUTER_BASE_URL },
                        label = { Text("OpenRouter") },
                    )
                    FilterChip(
                        selected = baseUrl.contains("api.openai.com"),
                        onClick = { baseUrl = "https://api.openai.com/v1" },
                        label = { Text("OpenAI") },
                    )
                }
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = c.buttonShape,
                )
                OutlinedTextField(
                    value = modelId,
                    onValueChange = { modelId = it },
                    label = { Text("Model ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = c.buttonShape,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LlmSettings.MODEL_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = modelId == preset,
                            onClick = { modelId = preset },
                            label = { Text(preset.substringAfter("/"), maxLines = 1) },
                        )
                    }
                }
                OutlinedTextField(
                    value = visionModelId,
                    onValueChange = { visionModelId = it },
                    label = { Text("Vision-модель опционально") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = c.buttonShape,
                )
                OutlinedTextField(
                    value = customExerciseUrl,
                    onValueChange = {
                        customExerciseUrl = it
                        customExerciseApiKey = ""
                    },
                    label = { Text("Свой URL базы упражнений") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = c.buttonShape,
                )
                OutlinedTextField(
                    value = customExerciseApiKey,
                    onValueChange = { customExerciseApiKey = it },
                    label = { Text("Ключ для своей базы упражнений") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = c.buttonShape,
                )

                when (connectionStatus) {
                    LlmConnectionStatus.Idle -> Unit
                    LlmConnectionStatus.Checking -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp).height(18.dp), strokeWidth = 2.dp, color = c.accent)
                        Text("Проверяем связь...", color = c.textSecondary, style = MaterialTheme.typography.labelSmall)
                    }
                    is LlmConnectionStatus.Success -> CoachBadge(text = "Готово: ${connectionStatus.message}", colorOverride = c.success)
                    is LlmConnectionStatus.Error -> CoachBadge(text = connectionStatus.message, colorOverride = c.danger)
                }

                CoachSecondaryButton(
                    text = "Проверить подключение",
                    onClick = { onTest(current()) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(current()) }) {
                Text("Сохранить", color = c.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = c.textSecondary)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileEditDialog(
    initial: UserProfile,
    onDismiss: () -> Unit,
    onSave: (UserProfile) -> Unit,
) {
    val c = CoachTheme.colors
    var ageText by remember { mutableStateOf(initial.age.toString()) }
    var heightText by remember { mutableStateOf(initial.heightCm.toString()) }
    var weightText by remember { mutableStateOf(initial.weightKg.toString()) }
    var goal by remember { mutableStateOf(initial.goal) }
    var injuries by remember { mutableStateOf(initial.injuries) }
    var days by remember { mutableStateOf(initial.trainingDays.toSet()) }
    var formError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = c.cardShape,
        title = { Text("Изменить анкету", color = c.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter(Char::isDigit) },
                        label = { Text("Возраст") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = c.buttonShape,
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter(Char::isDigit) },
                        label = { Text("Рост") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = c.buttonShape,
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.replace(",", ".") },
                        label = { Text("Вес") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = c.buttonShape,
                    )
                }
                formError?.let { message ->
                    Text(
                        text = message,
                        color = c.danger,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserGoal.entries.forEach { g ->
                        FilterChip(
                            selected = goal == g,
                            onClick = { goal = g },
                            label = { Text(g.label) },
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PROFILE_WEEK_DAYS.forEach { (iso, label) ->
                        val active = days.contains(iso)
                        FilterChip(
                            selected = active,
                            onClick = {
                                days = if (active && days.size > 1) days - iso else days + iso
                            },
                            label = { Text(label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = injuries,
                    onValueChange = { injuries = it },
                    label = { Text("Травмы и ограничения") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = c.buttonShape,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val age = ageText.toIntOrNull()
                if (age == null || age !in 14..90) {
                    formError = "Возраст должен быть от 14 до 90"
                    return@TextButton
                }
                val height = heightText.toIntOrNull()
                if (height == null || height !in 130..230) {
                    formError = "Рост должен быть от 130 до 230 см"
                    return@TextButton
                }
                val weight = weightText.replace(",", ".").toFloatOrNull()
                if (weight == null || weight !in 35f..220f) {
                    formError = "Вес должен быть от 35 до 220 кг"
                    return@TextButton
                }
                formError = null
                onSave(
                    initial.copy(
                        age = age,
                        heightCm = height,
                        weightKg = weight,
                        goal = goal,
                        trainingDays = days.sorted().ifEmpty { listOf(1, 3, 5) },
                        injuries = injuries.trim(),
                    ),
                )
            }) {
                Text("Сохранить", color = c.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = c.textSecondary)
            }
        },
    )
}
