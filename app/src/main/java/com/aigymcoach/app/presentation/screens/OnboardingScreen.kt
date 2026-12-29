package com.aigymcoach.app.presentation.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aigymcoach.app.domain.model.AppThemeMode
import com.aigymcoach.app.domain.model.CalibrationResultInput
import com.aigymcoach.app.domain.model.CalibrationTestItem
import com.aigymcoach.app.domain.model.CoachEmotion
import com.aigymcoach.app.domain.model.ExperienceLevel
import com.aigymcoach.app.domain.model.UserGoal
import com.aigymcoach.app.domain.model.UserProfile
import com.aigymcoach.app.domain.model.UserSex
import com.aigymcoach.app.presentation.components.CoachBadge
import com.aigymcoach.app.presentation.components.CoachCard
import com.aigymcoach.app.presentation.components.CoachPrimaryButton
import com.aigymcoach.app.presentation.components.CoachSecondaryButton
import com.aigymcoach.app.presentation.theme.CoachAssetResolver
import com.aigymcoach.app.presentation.theme.CoachTheme

private val WEEK_DAYS = listOf(
    1 to "Пн",
    2 to "Вт",
    3 to "Ср",
    4 to "Чт",
    5 to "Пт",
    6 to "Сб",
    7 to "Вс",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: UserProfile,
    calibrationTests: List<CalibrationTestItem>,
    initialStep: Int = 0,
    isBusy: Boolean,
    onSwitchTheme: (AppThemeMode) -> Unit,
    onPrepareCalibration: (UserProfile) -> Unit,
    onSkipCalibration: (UserProfile) -> Unit,
    onSubmitCalibration: (UserProfile, List<CalibrationResultInput>) -> Unit,
) {
    val c = CoachTheme.colors
    var step by remember(initialStep) {
        mutableStateOf(if (initialStep == 1 || calibrationTests.isNotEmpty()) 1 else 0)
    }

    var name by remember { mutableStateOf(initialProfile.name) }
    var sex by remember { mutableStateOf(initialProfile.sex) }
    var ageText by remember { mutableStateOf(initialProfile.age.toString()) }
    var heightText by remember { mutableStateOf(initialProfile.heightCm.toString()) }
    var weightText by remember {
        mutableStateOf(String.format(java.util.Locale.US, "%s", initialProfile.weightKg.toString()))
    }
    var goal by remember { mutableStateOf(initialProfile.goal) }
    var experience by remember { mutableStateOf(initialProfile.experience) }
    var injuries by remember { mutableStateOf(initialProfile.injuries) }
    var selectedDays by remember { mutableStateOf(initialProfile.trainingDays.toSet().ifEmpty { setOf(1, 3, 5) }) }
    var durationMin by remember { mutableStateOf(initialProfile.sessionDurationMinutes) }
    var themeMode by remember { mutableStateOf(initialProfile.themeMode) }
    var formError by remember { mutableStateOf<String?>(null) }
    val stepProgress by animateFloatAsState(
        targetValue = if (step == 0) 0.5f else 1.0f,
    )

    val testInputs = remember(calibrationTests) {
        mutableStateMapOf<String, String>().apply {
            calibrationTests.forEach { put(it.id, "") }
        }
    }

    fun buildProfile() = initialProfile.copy(
        name = name.trim(),
        sex = sex,
        age = ageText.toIntOrNull()?.coerceIn(14, 90) ?: initialProfile.age,
        heightCm = heightText.toIntOrNull()?.coerceIn(130, 230) ?: initialProfile.heightCm,
        weightKg = weightText.replace(",", ".").toFloatOrNull()?.coerceIn(35f, 220f) ?: initialProfile.weightKg,
        goal = goal,
        experience = experience,
        injuries = injuries.trim(),
        trainingDays = selectedDays.sorted(),
        sessionDurationMinutes = durationMin,
        themeMode = themeMode,
    )

    fun profileError(): String? {
        if (name.trim().isBlank()) return "Введи имя"
        val age = ageText.toIntOrNull()
        if (age == null || age !in 14..90) return "Возраст должен быть от 14 до 90"
        val height = heightText.toIntOrNull()
        if (height == null || height !in 130..230) return "Рост должен быть от 130 до 230 см"
        val weight = weightText.replace(",", ".").toFloatOrNull()
        if (weight == null || weight !in 35f..220f) return "Вес должен быть от 35 до 220 кг"
        return null
    }

    fun submitProfile(block: (UserProfile) -> Unit) {
        val error = profileError()
        if (error != null) {
            formError = error
            return
        }
        formError = null
        block(buildProfile())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
    ) {
        Text(
            text = if (step == 0) "Знакомство с тренером" else "Калибровка силы",
            style = MaterialTheme.typography.headlineLarge,
            color = c.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        CoachBadge(
            text = if (step == 0) "Шаг 1 из 2" else "Шаг 2 из 2",
            highlighted = true,
        )
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { stepProgress },
            modifier = Modifier.fillMaxWidth(),
            color = c.accent,
            trackColor = c.surfaceHighlight,
        )

        Spacer(Modifier.height(16.dp))

        formError?.let { message ->
            Text(text = message, color = c.danger, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
        }

        if (step == 0) {
            Text("Выбери тренера и стиль", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ThemeChoiceCard(
                    mode = AppThemeMode.BRUTAL_GYM,
                    selected = themeMode == AppThemeMode.BRUTAL_GYM,
                    onClick = {
                        themeMode = AppThemeMode.BRUTAL_GYM
                        onSwitchTheme(AppThemeMode.BRUTAL_GYM)
                    },
                    modifier = Modifier.weight(1f),
                )
                ThemeChoiceCard(
                    mode = AppThemeMode.ANIME_KAWAII,
                    selected = themeMode == AppThemeMode.ANIME_KAWAII,
                    onClick = {
                        themeMode = AppThemeMode.ANIME_KAWAII
                        onSwitchTheme(AppThemeMode.ANIME_KAWAII)
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(16.dp))

            CoachCard {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Имя") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = c.buttonShape,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UserSex.entries.forEach { option ->
                        FilterChip(
                            selected = sex == option,
                            onClick = { sex = option },
                            label = { Text(option.label) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        label = { Text("Рост, см") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = c.buttonShape,
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.replace(",", ".") },
                        label = { Text("Вес, кг") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = c.buttonShape,
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text("Цель", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UserGoal.entries.forEach { item ->
                        FilterChip(
                            selected = goal == item,
                            onClick = { goal = item },
                            label = { Text(item.label) },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Уровень подготовки", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExperienceLevel.entries.forEach { item ->
                        FilterChip(
                            selected = experience == item,
                            onClick = { experience = item },
                            label = { Text(item.label) },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Дни тренировок", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WEEK_DAYS.forEach { (iso, label) ->
                        val active = selectedDays.contains(iso)
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedDays = if (active && selectedDays.size > 1) {
                                    selectedDays - iso
                                } else {
                                    selectedDays + iso
                                }
                            },
                            label = { Text(label) },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Длительность занятия", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(45, 60, 75, 90).forEach { mins ->
                        FilterChip(
                            selected = durationMin == mins,
                            onClick = { durationMin = mins },
                            label = { Text("$mins мин") },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = injuries,
                    onValueChange = { injuries = it },
                    label = { Text("Травмы и ограничения") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    shape = c.buttonShape,
                )
            }

            Spacer(Modifier.height(16.dp))

            CoachPrimaryButton(
                text = if (isBusy) "Подготовка теста..." else "Перейти к тесту силы",
                enabled = !isBusy,
                onClick = {
                    submitProfile { p ->
                        onPrepareCalibration(p)
                        step = 1
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            CoachSecondaryButton(
                text = "Пройти тест позже",
                enabled = !isBusy,
                onClick = { submitProfile(onSkipCalibration) },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            if (isBusy && calibrationTests.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = c.accent)
                    Spacer(Modifier.height(12.dp))
                    Text("Составляем калибровочный тест", color = c.textSecondary)
                }
            } else {
                CoachCard(accentBorder = true) {
                    Text(
                        text = "Введи свои реальные максимумы без героизма. На старте новичок всегда получает Full Body.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                    )
                }
                Spacer(Modifier.height(12.dp))
                calibrationTests.forEach { test ->
                    CoachCard(
                        modifier = Modifier.padding(bottom = 10.dp),
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = test.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            CoachBadge(text = test.unit, highlighted = true)
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = testInputs[test.id].orEmpty(),
                            onValueChange = { testInputs[test.id] = it.replace(",", ".") },
                            label = { Text(test.inputLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = c.buttonShape,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CoachSecondaryButton(
                        text = "Назад",
                        onClick = { step = 0 },
                        modifier = Modifier.weight(0.4f),
                    )
                    CoachPrimaryButton(
                        text = if (isBusy) "Создаём план..." else "Запустить программу",
                        enabled = !isBusy,
                        onClick = {
                            val profileIssue = profileError()
                            val badTest = calibrationTests.firstOrNull { item ->
                                val v = testInputs[item.id]?.toFloatOrNull()
                                v == null || v <= 0f
                            }
                            when {
                                calibrationTests.isEmpty() -> formError = "Тесты ещё не загружены, попробуй позже"
                                profileIssue != null -> formError = profileIssue
                                badTest != null -> formError = "Заполни все тесты силы положительными числами"
                                else -> {
                                    formError = null
                                    val inputs = calibrationTests.map { item ->
                                        CalibrationResultInput(
                                            testId = item.id,
                                            name = item.name,
                                            value = testInputs[item.id]?.toFloatOrNull() ?: 0f,
                                            unit = item.unit,
                                        )
                                    }
                                    onSubmitCalibration(buildProfile(), inputs)
                                }
                            }
                        },
                        modifier = Modifier.weight(0.6f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                CoachSecondaryButton(
                    text = "Пройти тест позже",
                    enabled = !isBusy,
                    onClick = { submitProfile(onSkipCalibration) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun ThemeChoiceCard(
    mode: AppThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = CoachTheme.colors
    val context = LocalContext.current
    val avatarRes = remember(mode) {
        CoachAssetResolver.resolveDrawableRes(context, mode, CoachEmotion.IDLE)
    }

    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = c.cardShape,
        color = if (selected) c.accentSoft else c.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) c.accent else c.border),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = avatarRes),
                contentDescription = mode.coachName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(if (mode == AppThemeMode.BRUTAL_GYM) c.cardShape else CircleShape)
                    .border(1.5.dp, if (selected) c.accent else c.border, if (mode == AppThemeMode.BRUTAL_GYM) c.cardShape else CircleShape),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = mode.coachName,
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
            )
            Text(
                text = mode.displayTitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) c.accent else c.textMuted,
            )
        }
    }
}
