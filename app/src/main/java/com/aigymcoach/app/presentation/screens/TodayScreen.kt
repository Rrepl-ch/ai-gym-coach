package com.aigymcoach.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aigymcoach.app.domain.model.ExerciseLogEntry
import com.aigymcoach.app.domain.model.PlannedExercise
import com.aigymcoach.app.domain.model.SetNoteTag
import com.aigymcoach.app.domain.model.WorkoutPlan
import com.aigymcoach.app.presentation.components.CoachBadge
import com.aigymcoach.app.presentation.components.CoachCard
import com.aigymcoach.app.presentation.components.CoachPrimaryButton
import com.aigymcoach.app.presentation.components.CoachSecondaryButton
import com.aigymcoach.app.presentation.components.CompactRankBar
import com.aigymcoach.app.presentation.components.KbjuSummaryCard
import com.aigymcoach.app.presentation.components.ScreenBottomPadding
import com.aigymcoach.app.presentation.components.ThemeDecorativeTag
import com.aigymcoach.app.presentation.theme.CoachTheme
import com.aigymcoach.app.presentation.viewmodel.ActiveWorkoutState
import com.aigymcoach.app.presentation.viewmodel.MainUiState

@Composable
fun TodayScreen(
    state: MainUiState,
    activeWorkout: ActiveWorkoutState?,
    isBusy: Boolean,
    onStartWorkout: (WorkoutPlan) -> Unit,
    onCancelWorkout: () -> Unit,
    onToggleSet: (Int, Int) -> Unit,
    onUpdateSetValues: (Int, Int, Float, Int) -> Unit,
    onToggleExerciseTag: (Int, String) -> Unit,
    onUpdateExerciseNote: (Int, String) -> Unit,
    onStopRestTimer: () -> Unit,
    onOpenFinishSheet: () -> Unit,
    onOpenPhotoSheet: () -> Unit,
    onOpenExerciseMedia: (PlannedExercise) -> Unit,
    onMoveNextWorkoutToToday: () -> Unit,
    onRefreshRestTip: () -> Unit,
    onOpenCalibration: () -> Unit,
) {
    val c = CoachTheme.colors
    val todayPlan = state.todayPlan
    var showCancelConfirm by remember { mutableStateOf(false) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Сегодня",
                    style = MaterialTheme.typography.headlineLarge,
                    color = c.textPrimary,
                )
                if (state.pendingSyncCount > 0) {
                    CoachBadge(
                        text = "В очереди: ${state.pendingSyncCount}",
                        colorOverride = c.warning,
                    )
                } else {
                    ThemeDecorativeTag(state.themeMode.coachName)
                }
            }
        }

        item {
            CompactRankBar(rankProgress = state.rankProgress)
        }

        if (!state.profile.calibrationCompleted && activeWorkout == null) {
            item {
                CoachCard(accentBorder = true, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Тест силы отложен",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary,
                            )
                            Text(
                                text = "Пройди позже для точных весов",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textMuted,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = onOpenCalibration) {
                            Text("Пройти тест", color = c.accent)
                        }
                    }
                }
            }
        }

        if (activeWorkout != null) {
            if (activeWorkout.restTimerActive) {
                item {
                    RestTimerBanner(
                        secondsLeft = activeWorkout.restSecondsRemaining,
                        onSkip = onStopRestTimer,
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = activeWorkout.plan.dayTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = c.textPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CoachBadge(text = activeWorkout.plan.format.label, highlighted = true)
                            CoachBadge(text = "Активный режим")
                        }
                    }
                    TextButton(onClick = { showCancelConfirm = true }) {
                        Text("Отмена", color = c.textMuted)
                    }
                    if (showCancelConfirm) {
                        AlertDialog(
                            onDismissRequest = { showCancelConfirm = false },
                            title = { Text("Отменить тренировку?") },
                            text = { Text("Все подходы текущей тренировки будут потеряны.") },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        showCancelConfirm = false
                                        onCancelWorkout()
                                    },
                                ) {
                                    Text("Отменить тренировку", color = c.danger)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showCancelConfirm = false }) {
                                    Text("Продолжить")
                                }
                            },
                        )
                    }
                }
            }

            itemsIndexed(activeWorkout.exerciseLogs) { exIndex, exLog ->
                val planned = activeWorkout.plan.exercises.getOrNull(exIndex)
                ActiveExerciseCard(
                    planned = planned,
                    logEntry = exLog,
                    onOpenMedia = { if (planned != null) onOpenExerciseMedia(planned) },
                    onToggleSet = { setIdx -> onToggleSet(exIndex, setIdx) },
                    onUpdateSet = { setIdx, weight, reps -> onUpdateSetValues(exIndex, setIdx, weight, reps) },
                    onToggleTag = { tag -> onToggleExerciseTag(exIndex, tag) },
                    onNoteChange = { note -> onUpdateExerciseNote(exIndex, note) },
                )
            }

            val hasCompletedSet = activeWorkout.exerciseLogs.any { logEntry ->
                logEntry.sets.any { set -> set.completed }
            }
            item {
                CoachPrimaryButton(
                    text = "Завершить тренировку",
                    onClick = onOpenFinishSheet,
                    enabled = !isBusy && hasCompletedSet,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!hasCompletedSet) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Отметь хотя бы один подход",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textMuted,
                    )
                }
            }
        } else if (todayPlan != null) {
            item {
                KbjuSummaryCard(
                    dayLabel = "День тренировки",
                    kbju = state.athleteState.trainingDayKbju,
                )
            }

            item {
                CoachCard(accentBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = todayPlan.dayTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = c.textPrimary,
                        )
                        CoachBadge(text = todayPlan.format.label, highlighted = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoachBadge(text = "Цикл ${todayPlan.mesocycleNumber}")
                        CoachBadge(text = "Неделя ${todayPlan.weekNumber}")
                        CoachBadge(text = "${todayPlan.estimatedMinutes} мин")
                        if (todayPlan.isDeload) {
                            CoachBadge(text = "Разгрузка", colorOverride = c.warning)
                        }
                    }
                }
            }

            itemsIndexed(todayPlan.exercises) { _, ex ->
                PlannedExerciseRowCard(
                    exercise = ex,
                    onClick = { onOpenExerciseMedia(ex) },
                )
            }

            item {
                CoachPrimaryButton(
                    text = "Начать тренировку",
                    onClick = { onStartWorkout(todayPlan) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                CoachSecondaryButton(
                    text = "Отправить фотоотчёт тренеру",
                    onClick = onOpenPhotoSheet,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            // REST DAY
            item {
                KbjuSummaryCard(
                    dayLabel = "День отдыха",
                    kbju = state.athleteState.restDayKbju,
                )
            }

            item {
                CoachCard(accentBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Восстановление",
                            style = MaterialTheme.typography.headlineSmall,
                            color = c.textPrimary,
                        )
                        IconButton(onClick = onRefreshRestTip) {
                            Icon(Icons.Default.Refresh, contentDescription = "Обновить совет", tint = c.accent)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.athleteState.coachLastComment.ifBlank {
                            "Сон, вода, норма белка и спокойная прогулка помогут восстановиться быстрее."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                    )
                }
            }

            val next = state.nextUpcomingPlan
            if (next != null) {
                item {
                    CoachCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "Следующая тренировка",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textMuted,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = next.dayTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.textPrimary,
                                )
                            }
                            CoachBadge(text = next.format.label, highlighted = true)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CoachBadge(text = next.dateIso)
                            CoachBadge(text = "${next.exercises.size} упражнений")
                        }
                        Spacer(Modifier.height(14.dp))
                        CoachPrimaryButton(
                            text = "Перенести тренировку на сегодня",
                            onClick = onMoveNextWorkoutToToday,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item {
                CoachSecondaryButton(
                    text = "Отправить фотоотчёт тренеру",
                    onClick = onOpenPhotoSheet,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun RestTimerBanner(
    secondsLeft: Int,
    onSkip: () -> Unit,
) {
    val c = CoachTheme.colors
    val min = secondsLeft / 60
    val sec = secondsLeft % 60
    val formatted = String.format(java.util.Locale.US, "%02d:%02d", min, sec)

    CoachCard(accentBorder = true, elevated = true, contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Отдых", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                    Text(formatted, style = MaterialTheme.typography.headlineSmall, color = c.accent)
                }
            }
            TextButton(onClick = onSkip) {
                Text("Пропустить", color = c.textPrimary)
            }
        }
    }
}

@Composable
private fun PlannedExerciseRowCard(
    exercise: PlannedExercise,
    onClick: () -> Unit,
) {
    val c = CoachTheme.colors
    CoachCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                CoachBadge(text = exercise.primaryMuscle, highlighted = false)
            }
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Техника",
                tint = c.accent,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StructuredStatCell("Объём", "${exercise.sets} × ${exercise.targetReps}", Modifier.weight(1f))
            StructuredStatCell(
                "Вес",
                if (exercise.isBodyweight || exercise.targetWeightKg <= 0f) "Свой вес" else "${formatWeight(exercise.targetWeightKg)} кг",
                Modifier.weight(1f),
            )
            StructuredStatCell("Отдых", "${exercise.restSeconds} сек", Modifier.weight(0.9f))
        }
    }
}

@Composable
private fun StructuredStatCell(label: String, value: String, modifier: Modifier = Modifier) {
    val c = CoachTheme.colors
    Column(
        modifier = modifier
            .clip(c.chipShape)
            .background(c.surfaceElevated)
            .border(1.dp, c.border, c.chipShape)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
        Text(text = value, style = MaterialTheme.typography.labelMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveExerciseCard(
    planned: PlannedExercise?,
    logEntry: ExerciseLogEntry,
    onOpenMedia: () -> Unit,
    onToggleSet: (Int) -> Unit,
    onUpdateSet: (Int, Float, Int) -> Unit,
    onToggleTag: (String) -> Unit,
    onNoteChange: (String) -> Unit,
) {
    val c = CoachTheme.colors
    CoachCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenMedia),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(logEntry.exerciseName, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                if (planned != null) {
                    Spacer(Modifier.height(4.dp))
                    CoachBadge(text = planned.primaryMuscle, highlighted = true)
                }
            }
            CoachBadge(text = "Видео")
        }

        Spacer(Modifier.height(10.dp))

        logEntry.sets.forEachIndexed { idx, set ->
            var wText by remember(set.setNumber, logEntry.exerciseId) { mutableStateOf(formatWeight(set.actualWeightKg)) }
            var rText by remember(set.setNumber, logEntry.exerciseId) { mutableStateOf(set.actualReps.toString()) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = { onToggleSet(idx) }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = if (set.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = "Отметить подход",
                        tint = if (set.completed) c.success else c.textMuted,
                    )
                }
                Text(
                    text = "${set.setNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.textSecondary,
                    modifier = Modifier.width(18.dp),
                )
                OutlinedTextField(
                    value = wText,
                    onValueChange = {
                        wText = it.replace(",", ".")
                        onUpdateSet(idx, wText.toFloatOrNull() ?: 0f, rText.toIntOrNull() ?: 0)
                    },
                    label = { Text("кг") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = c.buttonShape,
                )
                OutlinedTextField(
                    value = rText,
                    onValueChange = {
                        rText = it.filter(Char::isDigit)
                        onUpdateSet(idx, wText.toFloatOrNull() ?: 0f, rText.toIntOrNull() ?: 0)
                    },
                    label = { Text("повт") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = c.buttonShape,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Быстрые заметки", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
        Spacer(Modifier.height(4.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SetNoteTag.entries.forEach { tag ->
                val selected = logEntry.tags.contains(tag.label)
                FilterChip(
                    selected = selected,
                    onClick = { onToggleTag(tag.label) },
                    label = { Text(tag.label, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = logEntry.customNote,
            onValueChange = onNoteChange,
            label = { Text("Своя заметка") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = c.buttonShape,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinishWorkoutSheet(
    onDismiss: () -> Unit,
    onConfirm: (rpe: Int, wellbeing: Int, comment: String) -> Unit,
) {
    val c = CoachTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rpe by remember { mutableFloatStateOf(7f) }
    var wellbeing by remember { mutableFloatStateOf(4f) }
    var comment by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface,
        shape = c.cardShape,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Итоговый отчёт",
                style = MaterialTheme.typography.headlineSmall,
                color = c.textPrimary,
            )
            Spacer(Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Тяжесть RPE", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                CoachBadge(text = "${rpe.toInt()} из 10", highlighted = true)
            }
            Slider(
                value = rpe,
                onValueChange = { rpe = it },
                valueRange = 1f..10f,
                steps = 8,
                colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent),
            )

            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Самочувствие", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                CoachBadge(text = "${wellbeing.toInt()} из 5", highlighted = true)
            }
            Slider(
                value = wellbeing,
                onValueChange = { wellbeing = it },
                valueRange = 1f..5f,
                steps = 3,
                colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent),
            )

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = { Text("Комментарий тренеру") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
                shape = c.buttonShape,
            )

            Spacer(Modifier.height(16.dp))
            CoachPrimaryButton(
                text = "Отправить отчёт",
                onClick = { onConfirm(rpe.toInt(), wellbeing.toInt(), comment) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun formatWeight(value: Float): String {
    return if (value % 1f == 0f) value.toInt().toString() else String.format(java.util.Locale.US, "%.1f", value)
}
