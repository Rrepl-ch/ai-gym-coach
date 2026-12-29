package com.aigymcoach.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aigymcoach.app.domain.model.PlannedExercise
import com.aigymcoach.app.domain.model.WorkoutPlan
import com.aigymcoach.app.presentation.components.CoachBadge
import com.aigymcoach.app.presentation.components.CoachCard
import com.aigymcoach.app.presentation.components.CoachPrimaryButton
import com.aigymcoach.app.presentation.components.ScreenBottomPadding
import com.aigymcoach.app.presentation.theme.CoachTheme
import com.aigymcoach.app.presentation.viewmodel.MainUiState

@Composable
fun PlanScreen(
    state: MainUiState,
    isBusy: Boolean,
    onGenerateNextMesocycle: () -> Unit,
    onStartWorkout: (WorkoutPlan) -> Unit,
    onOpenExerciseMedia: (PlannedExercise) -> Unit,
) {
    val c = CoachTheme.colors
    val grouped = state.workoutPlans.groupBy { it.mesocycleNumber }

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
                text = "План",
                style = MaterialTheme.typography.headlineLarge,
                color = c.textPrimary,
            )
        }

        item {
            CoachCard(accentBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Макроцикл", style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                        Text(
                            text = "Месяц ${state.athleteState.currentMacrocycleMonth} из ${state.athleteState.macrocycleTotalMonths}",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                        )
                    }
                    CoachBadge(text = state.athleteState.currentFormat.label, highlighted = true)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoachBadge(text = "Мезоцикл ${state.athleteState.currentMesocycle}")
                    CoachBadge(text = "Неделя ${state.athleteState.currentWeek}")
                    CoachBadge(text = "Прогрессия + Deload")
                }
            }
        }

        if (grouped.isEmpty()) {
            item {
                CoachCard {
                    Text(
                        text = "План ещё не сформирован",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Создай ближайший 4-недельный мезоцикл на базе своего профиля.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary,
                    )
                }
            }
        } else {
            grouped.forEach { (meso, mesocyclePlans) ->
                item {
                    Text(
                        text = "Мезоцикл $meso",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.textPrimary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }

                mesocyclePlans.groupBy { it.weekNumber }.forEach { (week, plans) ->
                    val isDeloadWeek = plans.any { it.isDeload }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Неделя $week",
                                style = MaterialTheme.typography.headlineSmall,
                                color = c.textPrimary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CoachBadge(text = "Цикл $meso")
                                if (isDeloadWeek) {
                                    CoachBadge(text = "Deload", colorOverride = c.warning)
                                }
                            }
                        }
                    }

                    items(plans) { plan ->
                        val isTodayOrNextPlan = !plan.isCompleted &&
                            (plan.id == state.todayPlan?.id || plan.id == state.nextUpcomingPlan?.id)
                        CoachCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(plan.dayTitle, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                    Text(plan.dateIso, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CoachBadge(text = plan.format.label, highlighted = true)
                                    if (plan.isCompleted) {
                                        CoachBadge(text = "Готово", colorOverride = c.success)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            plan.exercises.forEach { ex ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenExerciseMedia(ex) }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = ex.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.textSecondary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${ex.sets} × ${ex.targetReps}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.textPrimary,
                                    )
                                }
                            }
                            if (isTodayOrNextPlan) {
                                Spacer(Modifier.height(8.dp))
                                CoachPrimaryButton(
                                    text = "Начать тренировку",
                                    onClick = { onStartWorkout(plan) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            CoachPrimaryButton(
                text = if (isBusy) "Генерация цикла..." else "Создать следующий мезоцикл",
                enabled = !isBusy,
                onClick = onGenerateNextMesocycle,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
