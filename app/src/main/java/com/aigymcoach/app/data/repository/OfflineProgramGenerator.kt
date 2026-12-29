package com.aigymcoach.app.data.repository

import com.aigymcoach.app.domain.model.CalibrationResultInput
import com.aigymcoach.app.domain.model.CalibrationTestItem
import com.aigymcoach.app.domain.model.ExperienceLevel
import com.aigymcoach.app.domain.model.KbjuTargets
import com.aigymcoach.app.domain.model.PlannedExercise
import com.aigymcoach.app.domain.model.UserGoal
import com.aigymcoach.app.domain.model.UserProfile
import com.aigymcoach.app.domain.model.UserSex
import com.aigymcoach.app.domain.model.WorkoutFormat
import com.aigymcoach.app.domain.model.WorkoutPlan
import java.time.LocalDate
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Deterministic offline fallback generator used when no API key is configured
 * or network is unavailable. Always starts beginners with Full Body + Week 4 Deload.
 */
object OfflineProgramGenerator {

    fun defaultCalibrationTests(): List<CalibrationTestItem> = listOf(
        CalibrationTestItem("pushups", "Отжимания от пола", "повт", "Максимум за подход", false),
        CalibrationTestItem("squats", "Приседания со своим весом", "повт", "Максимум за подход", false),
        CalibrationTestItem("pullups", "Подтягивания или австралийские", "повт", "Максимум за подход", false),
        CalibrationTestItem("plank", "Планка", "сек", "Время удержания", false),
        CalibrationTestItem("bench", "Жим штанги лёжа", "кг", "Уверенный вес на 8 повторов", true),
    )

    fun computeKbju(profile: UserProfile): Pair<KbjuTargets, KbjuTargets> {
        val base = (10f * profile.weightKg) + (6.25f * profile.heightCm) - (5f * profile.age) +
            if (profile.sex == UserSex.MALE) 5f else -161f
        val tdee = base * 1.48f
        val adjustment = when (profile.goal) {
            UserGoal.MASS_GAIN -> 280f
            UserGoal.STRENGTH -> 180f
            UserGoal.RECOMP -> 0f
            UserGoal.FAT_LOSS -> -380f
        }
        val trainingCals = (tdee + adjustment + 160f).roundToInt().coerceAtLeast(1400)
        val restCals = (tdee + adjustment - 140f).roundToInt().coerceAtLeast(1250)

        val protein = (profile.weightKg * 1.9f).roundToInt().coerceAtLeast(90)
        val fatTraining = (profile.weightKg * 0.9f).roundToInt().coerceAtLeast(45)
        val fatRest = (profile.weightKg * 0.85f).roundToInt().coerceAtLeast(45)

        val carbsTraining = ((trainingCals - protein * 4 - fatTraining * 9) / 4).coerceAtLeast(80)
        val carbsRest = ((restCals - protein * 4 - fatRest * 9) / 4).coerceAtLeast(60)

        return KbjuTargets(trainingCals, protein, fatTraining, carbsTraining) to
            KbjuTargets(restCals, protein, fatRest, carbsRest)
    }

    fun generateTrainingOffsets(trainingDaysIso: List<Int>, weeks: Int = 4): List<Int> {
        val validDays = trainingDaysIso.distinct().sorted().ifEmpty { listOf(1, 3, 5) }
        val today = LocalDate.now()
        val offsets = mutableListOf<Int>()
        for (offset in 0 until weeks * 7) {
            val dayOfWeek = today.plusDays(offset.toLong()).dayOfWeek.value
            if (validDays.contains(dayOfWeek)) {
                offsets.add(offset)
            }
        }
        if (offsets.isEmpty()) offsets.addAll(listOf(0, 2, 4))
        return offsets
    }

    fun generateFourWeekPlan(
        profile: UserProfile,
        calibrationResults: List<CalibrationResultInput> = emptyList(),
        mesocycleNumber: Int = 1,
        startingFormat: WorkoutFormat = WorkoutFormat.FULL_BODY,
        baseWeights: Map<String, Float> = emptyMap(),
    ): List<WorkoutPlan> {
        val effectiveFormat = if (mesocycleNumber == 1 && profile.experience == ExperienceLevel.BEGINNER) {
            WorkoutFormat.FULL_BODY
        } else {
            startingFormat
        }

        val benchInput = calibrationResults.firstOrNull { it.testId.contains("bench") }?.value ?: 0f
        val baseBench = baseWeights["bench_press"] ?: if (benchInput > 0f) roundTo2_5(benchInput) else {
            if (profile.sex == UserSex.MALE) 40f else 20f
        }
        val baseSquat = baseWeights["barbell_squat"] ?: roundTo2_5(baseBench * 1.25f)
        val baseRdl = baseWeights["romanian_deadlift"] ?: roundTo2_5(baseBench * 1.1f)
        val baseRow = baseWeights["seated_cable_row"] ?: roundTo2_5(baseBench * 0.85f)
        val baseLat = baseWeights["lat_pulldown"] ?: roundTo2_5(baseBench * 0.85f)
        val baseOhp = baseWeights["dumbbell_shoulder_press"] ?: roundTo2_5((baseBench * 0.28f).coerceAtLeast(6f))
        val baseCurl = baseWeights["dumbbell_curl"] ?: roundTo2_5((baseBench * 0.2f).coerceAtLeast(5f))
        val baseTriceps = baseWeights["triceps_pushdown"] ?: roundTo2_5((baseBench * 0.35f).coerceAtLeast(10f))

        val offsets = generateTrainingOffsets(profile.trainingDays, weeks = 4)
        val today = LocalDate.now()

        return offsets.mapIndexed { idx, offset ->
            val week = (offset / 7) + 1
            val isDeload = week == 4
            val progression = if (isDeload) {
                0.72f
            } else {
                java.lang.Math.pow(1.025, (week - 1).toDouble()).toFloat()
            }
            val setsMain = if (isDeload) 2 else if (week == 3) 4 else 3
            val setsAux = if (isDeload) 2 else 3
            val variant = idx % 3

            val dayTitle = when (effectiveFormat) {
                WorkoutFormat.FULL_BODY -> when (variant) {
                    0 -> "База A"
                    1 -> "База B"
                    else -> "База C"
                }
                WorkoutFormat.UPPER_LOWER -> if (idx % 2 == 0) "Верх тела" else "Низ тела"
                WorkoutFormat.PUSH_PULL_LEGS -> when (variant) {
                    0 -> "Жим"
                    1 -> "Тяга"
                    else -> "Ноги"
                }
                WorkoutFormat.DELOAD -> "Разгрузка"
            }

            val exercises = buildExercises(
                variant = variant,
                format = if (isDeload) WorkoutFormat.FULL_BODY else effectiveFormat,
                setsMain = setsMain,
                setsAux = setsAux,
                progression = progression,
                baseBench = baseBench,
                baseSquat = baseSquat,
                baseRdl = baseRdl,
                baseRow = baseRow,
                baseLat = baseLat,
                baseOhp = baseOhp,
                baseCurl = baseCurl,
                baseTriceps = baseTriceps,
            )

            WorkoutPlan(
                id = UUID.randomUUID().toString(),
                dateIso = today.plusDays(offset.toLong()).toString(),
                mesocycleNumber = mesocycleNumber,
                weekNumber = week,
                dayTitle = if (isDeload) "Разгрузка" else dayTitle,
                format = if (isDeload) WorkoutFormat.DELOAD else effectiveFormat,
                isDeload = isDeload,
                isCompleted = false,
                estimatedMinutes = profile.sessionDurationMinutes,
                exercises = exercises,
            )
        }
    }

    private fun buildExercises(
        variant: Int,
        format: WorkoutFormat,
        setsMain: Int,
        setsAux: Int,
        progression: Float,
        baseBench: Float,
        baseSquat: Float,
        baseRdl: Float,
        baseRow: Float,
        baseLat: Float,
        baseOhp: Float,
        baseCurl: Float,
        baseTriceps: Float,
    ): List<PlannedExercise> {
        if (format == WorkoutFormat.UPPER_LOWER && variant % 2 == 1) {
            return listOf(
                PlannedExercise("barbell_squat", "Приседания со штангой", "Квадрицепсы", listOf("Ягодицы", "Кор"), setsMain, "8–10", roundTo2_5(baseSquat * progression), 120),
                PlannedExercise("romanian_deadlift", "Румынская тяга", "Бицепс бедра", listOf("Ягодицы", "Поясница"), setsMain, "8–10", roundTo2_5(baseRdl * progression), 120),
                PlannedExercise("walking_lunges", "Выпады с гантелями", "Квадрицепсы", listOf("Ягодицы"), setsAux, "10–12", roundTo2_5(baseSquat * progression * 0.5f), 90),
                PlannedExercise("calf_raise", "Подъём на носки стоя", "Икры", emptyList(), setsAux, "12–15", roundTo2_5(baseSquat * progression * 0.35f), 60),
                PlannedExercise("plank", "Планка", "Кор", listOf("Плечи"), 3, "45 сек", 0f, 60, isBodyweight = true),
            )
        }

        return when (variant % 3) {
            0 -> listOf(
                PlannedExercise("barbell_squat", "Приседания со штангой", "Квадрицепсы", listOf("Ягодицы", "Кор"), setsMain, "8–10", roundTo2_5(baseSquat * progression), 120),
                PlannedExercise("bench_press", "Жим штанги лёжа", "Грудь", listOf("Трицепс", "Передняя дельта"), setsMain, "8–10", roundTo2_5(baseBench * progression), 120),
                PlannedExercise("seated_cable_row", "Тяга горизонтального блока", "Средняя спина", listOf("Широчайшие", "Бицепс"), setsMain, "10–12", roundTo2_5(baseRow * progression), 90),
                PlannedExercise("lateral_raise", "Махи гантелями в стороны", "Средняя дельта", listOf("Трапеции"), setsAux, "12–15", roundTo2_5((baseOhp * 0.55f * progression).coerceAtLeast(4f)), 60),
                PlannedExercise("plank", "Планка", "Кор", listOf("Плечи"), 3, "45 сек", 0f, 60, isBodyweight = true),
            )
            1 -> listOf(
                PlannedExercise("romanian_deadlift", "Румынская тяга", "Бицепс бедра", listOf("Ягодицы", "Поясница"), setsMain, "8–10", roundTo2_5(baseRdl * progression), 120),
                PlannedExercise("incline_dumbbell_press", "Жим гантелей на наклонной скамье", "Верх груди", listOf("Передняя дельта", "Трицепс"), setsMain, "8–12", roundTo2_5((baseBench * 0.36f * progression).coerceAtLeast(8f)), 90),
                PlannedExercise("lat_pulldown", "Тяга верхнего блока", "Широчайшие", listOf("Бицепс", "Задняя дельта"), setsMain, "10–12", roundTo2_5(baseLat * progression), 90),
                PlannedExercise("dumbbell_curl", "Подъём гантелей на бицепс", "Бицепс", listOf("Предплечья"), setsAux, "10–12", roundTo2_5(baseCurl * progression), 60),
                PlannedExercise("triceps_pushdown", "Разгибания рук на блоке", "Трицепс", emptyList(), setsAux, "10–12", roundTo2_5(baseTriceps * progression), 60),
            )
            else -> listOf(
                PlannedExercise("goblet_squat", "Гоблет-приседания", "Квадрицепсы", listOf("Ягодицы", "Кор"), setsMain, "10–12", roundTo2_5((baseSquat * 0.38f * progression).coerceAtLeast(10f)), 90),
                PlannedExercise("dumbbell_shoulder_press", "Жим гантелей сидя", "Плечи", listOf("Трицепс"), setsMain, "8–12", roundTo2_5(baseOhp * progression), 90),
                PlannedExercise("barbell_row", "Тяга штанги в наклоне", "Спина", listOf("Задняя дельта", "Бицепс"), setsMain, "8–10", roundTo2_5(baseRow * progression), 90),
                PlannedExercise("pushups", "Отжимания от пола", "Грудь", listOf("Трицепс", "Кор"), setsAux, "10–15", 0f, 60, isBodyweight = true),
                PlannedExercise("plank", "Планка", "Кор", listOf("Плечи"), 3, "50 сек", 0f, 60, isBodyweight = true),
            )
        }
    }

    fun roundTo2_5(value: Float): Float = ((value / 2.5f).roundToInt() * 2.5f).coerceAtLeast(2.5f)
}
