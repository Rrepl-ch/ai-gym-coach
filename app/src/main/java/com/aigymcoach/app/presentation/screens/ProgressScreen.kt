package com.aigymcoach.app.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aigymcoach.app.domain.model.WorkoutLog
import com.aigymcoach.app.presentation.components.CoachBadge
import com.aigymcoach.app.presentation.components.CoachCard
import com.aigymcoach.app.presentation.components.CoachPrimaryButton
import com.aigymcoach.app.presentation.components.CompactRankBar
import com.aigymcoach.app.presentation.theme.CoachTheme
import com.aigymcoach.app.presentation.viewmodel.MainUiState
import java.io.File

@Composable
fun ProgressScreen(
    state: MainUiState,
    onOpenPhotoSheet: () -> Unit,
) {
    val c = CoachTheme.colors
    val recentLogsChrono = state.workoutLogs.sortedBy { it.createdAtMillis }.takeLast(8)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 14.dp,
            bottom = 110.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Прогресс",
                style = MaterialTheme.typography.headlineLarge,
                color = c.textPrimary,
            )
        }

        item {
            CompactRankBar(rankProgress = state.rankProgress)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatTile("Тренировки", "${state.rankProgress.completedWorkouts}", Modifier.weight(1f))
                StatTile("Серия", "${state.rankProgress.currentStreak}", Modifier.weight(1f))
                StatTile("Фотоотчёты", "${state.rankProgress.photoCheckInsCount}", Modifier.weight(1f))
            }
        }

        // Volume / weight chart
        item {
            CoachCard {
                Text(
                    text = "Динамика тоннажа",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                )
                Spacer(Modifier.height(10.dp))
                if (recentLogsChrono.size < 2) {
                    Text(
                        text = "Заверши минимум две тренировки для графика нагрузки.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textMuted,
                    )
                } else {
                    VolumeChart(
                        logs = recentLogsChrono,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                    )
                }
            }
        }

        // Photo gallery "До / После"
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Фотоотчёты",
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.textPrimary,
                )
                CoachBadge(text = "До / После", highlighted = true)
            }
        }

        item {
            CoachPrimaryButton(
                text = "Добавить фотоотчёт",
                onClick = onOpenPhotoSheet,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.photoCheckIns.isEmpty()) {
            item {
                CoachCard {
                    Text(
                        text = "Галерея пока пуста. Снимки хранятся приватно на устройстве.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textMuted,
                    )
                }
            }
        } else {
            items(state.photoCheckIns, key = { it.id }) { item ->
                CoachCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CoachBadge(text = item.dateIso)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CoachBadge(text = item.rankTitle, highlighted = true)
                            if (item.bodyWeightKg != null) {
                                CoachBadge(text = "${item.bodyWeightKg} кг")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(c.cardShape)
                            .background(c.surfaceElevated)
                            .border(1.dp, c.border, c.cardShape),
                    ) {
                        AsyncImage(
                            model = File(item.localPath),
                            contentDescription = item.dateIso,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (item.coachComment.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = state.themeMode.coachName,
                            style = MaterialTheme.typography.labelMedium,
                            color = c.accent,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.coachComment,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textPrimary,
                        )
                    }
                    if (!item.syncedWithLlm) {
                        Spacer(Modifier.height(6.dp))
                        CoachBadge(text = "Ожидает анализа", colorOverride = c.warning)
                    }
                }
            }
        }

        // Workout history
        item {
            Text(
                text = "История тренировок",
                style = MaterialTheme.typography.headlineSmall,
                color = c.textPrimary,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        if (state.workoutLogs.isEmpty()) {
            item {
                CoachCard {
                    Text(
                        text = "История тренировок появится после первого завершённого занятия.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textMuted,
                    )
                }
            }
        } else {
            items(state.workoutLogs, key = { it.id }) { log ->
                CoachCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(log.dayTitle, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                            Text(log.dateIso, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                        }
                        CoachBadge(text = log.format.label, highlighted = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoachBadge(text = "${log.totalVolumeKg.toInt()} кг")
                        CoachBadge(text = "RPE ${log.rpe}")
                        CoachBadge(text = "${log.xpAwarded} XP", colorOverride = c.success)
                    }
                    if (log.coachFeedback.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = log.coachFeedback,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val c = CoachTheme.colors
    CoachCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = c.accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
    }
}

@Composable
private fun VolumeChart(logs: List<WorkoutLog>, modifier: Modifier = Modifier) {
    val c = CoachTheme.colors
    val maxVal = (logs.maxOfOrNull { it.totalVolumeKg } ?: 1f).coerceAtLeast(1f)
    val minVal = (logs.minOfOrNull { it.totalVolumeKg } ?: 0f)
    val span = (maxVal - minVal).coerceAtLeast(1f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 16f
        val stepX = if (logs.size > 1) (w - pad * 2) / (logs.size - 1) else 0f

        val path = Path()
        logs.forEachIndexed { i, log ->
            val x = pad + i * stepX
            val normalized = (log.totalVolumeKg - minVal) / span
            val y = h - pad - normalized * (h - pad * 2)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = c.accent, radius = 6f, center = Offset(x, y))
        }
        drawPath(
            path = path,
            color = c.accent,
            style = Stroke(width = 4f, cap = StrokeCap.Round),
        )
    }
}
