package com.aigymcoach.app.presentation.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.aigymcoach.app.domain.model.WorkoutLog
import com.aigymcoach.app.presentation.theme.CoachTheme

@Composable
fun StrengthChart(
    logs: List<WorkoutLog>,
    exerciseName: String,
    modifier: Modifier = Modifier,
) {
    val c = CoachTheme.colors
    val points = remember(logs, exerciseName) {
        calculateStrengthPoints(logs, exerciseName)
    }
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
    }

    if (points.isEmpty()) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Нет данных по завершённым подходам.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.textMuted,
            )
        }
        return
    }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val densityValue = density
        val horizontalPadding = 24f * densityValue
        val topPadding = 18f * densityValue
        val bottomPadding = 34f * densityValue
        val chartWidth = (width - horizontalPadding * 2f).coerceAtLeast(1f)
        val chartHeight = (height - topPadding - bottomPadding).coerceAtLeast(1f)
        val minWeight = points.minOf { it.maxWeightKg }
        val maxWeight = points.maxOf { it.maxWeightKg }
        val weightSpan = maxWeight - minWeight
        val stepX = if (points.size > 1) chartWidth / (points.size - 1) else 0f

        labelPaint.color = c.textMuted.toArgb()
        labelPaint.textSize = 11f * densityValue

        repeat(3) { index ->
            val y = topPadding + chartHeight * index / 2f
            drawLine(
                color = c.border.copy(alpha = 0.45f),
                start = Offset(horizontalPadding, y),
                end = Offset(horizontalPadding + chartWidth, y),
                strokeWidth = 1f,
            )
        }

        val centers = points.mapIndexed { index, point ->
            val x = if (points.size == 1) {
                horizontalPadding + chartWidth / 2f
            } else {
                horizontalPadding + index * stepX
            }
            val normalized = if (weightSpan > 0f) {
                (point.maxWeightKg - minWeight) / weightSpan
            } else {
                0.5f
            }
            val y = topPadding + chartHeight - normalized * chartHeight
            Offset(x, y)
        }

        val path = Path()
        centers.forEachIndexed { index, center ->
            if (index == 0) path.moveTo(center.x, center.y) else path.lineTo(center.x, center.y)
        }
        drawPath(
            path = path,
            color = c.accent,
            style = Stroke(width = 3f * densityValue, cap = StrokeCap.Round),
        )
        centers.forEach { center ->
            drawCircle(
                color = c.accent,
                radius = 5f * densityValue,
                center = center,
            )
        }

        // Keep date labels readable when there are many workout dates.
        val labelStep = ((points.size + 4) / 5).coerceAtLeast(1)
        points.forEachIndexed { index, point ->
            if (index % labelStep != 0 && index != points.lastIndex) return@forEachIndexed
            val label = point.date
            val labelWidth = labelPaint.measureText(label)
            val labelX = (centers[index].x - labelWidth / 2f)
                .coerceIn(0f, (width - labelWidth).coerceAtLeast(0f))
            drawContext.canvas.nativeCanvas.drawText(
                label,
                labelX,
                height - 8f * densityValue,
                labelPaint,
            )
        }
    }
}

private data class StrengthPoint(
    val date: String,
    val maxWeightKg: Float,
)

private fun calculateStrengthPoints(
    logs: List<WorkoutLog>,
    exerciseName: String,
): List<StrengthPoint> = logs
    .flatMap { log ->
        log.exercises
            .filter { it.exerciseName == exerciseName }
            .flatMap { it.sets }
            .filter { it.completed }
            .map { set -> log.dateIso to set.actualWeightKg }
    }
    .groupBy(
        keySelector = { it.first },
        valueTransform = { it.second },
    )
    .mapNotNull { (date, weights) ->
        weights.maxOrNull()?.let { maxWeight -> StrengthPoint(date, maxWeight) }
    }
    .sortedBy { it.date }
