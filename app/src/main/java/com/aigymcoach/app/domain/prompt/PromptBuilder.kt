package com.aigymcoach.app.domain.prompt

import com.aigymcoach.app.domain.model.AppThemeMode
import com.aigymcoach.app.domain.model.AthleteState
import com.aigymcoach.app.domain.model.CalibrationResultInput
import com.aigymcoach.app.domain.model.ExerciseInfo
import com.aigymcoach.app.domain.model.ExperienceLevel
import com.aigymcoach.app.domain.model.UserProfile
import com.aigymcoach.app.domain.model.WorkoutLog
import com.aigymcoach.app.domain.model.WorkoutPlan
import java.time.LocalDate

/**
 * Centralized repository of all LLM system and user prompts.
 * Keeps character personas, safety rules, Full Body progression rules,
 * and strict JSON schemas strictly isolated from UI and networking code.
 */
object PromptBuilder {

    fun personaBlock(mode: AppThemeMode): String = when (mode) {
        AppThemeMode.BRUTAL_GYM -> """
            ПЕРСОНАЖ: Тренер Василис.
            ОБРАЗ: Массивный суровый олдскульный качок, бородатый здоровяк в майке.
            ОБЯЗАТЕЛЬНОЕ ОБРАЩЕНИЕ: В КАЖДОЙ реплике пользователю, во всех полях coachMessage, обязательно обращайся к нему словом «салага».
            ХАРАКТЕР: Жёсткий, прямой, по делу, без сюсюканья, с олдскульной мужской мотивацией. Никакой токсичности, унижений или опасных советов. Безопасная техника всегда на первом месте.
        """.trimIndent()

        AppThemeMode.ANIME_KAWAII -> """
            ПЕРСОНАЖ: Тренер Юки.
            ОБРАЗ: Милая, заботливая, слегка застенчивая и эмоциональная аниме-тян с розовыми волосами, рубиновыми глазами и маленькими белыми рожками.
            ОБЯЗАТЕЛЬНОЕ ОБРАЩЕНИЕ: В КАЖДОЙ реплике пользователю, во всех полях coachMessage, обязательно обращайся к нему словом «братик».
            ХАРАКТЕР: Тёплая, нежная, поддерживающая. Искренне радуется прогрессу, переживает при перетрене, усталости или пропуске, но всегда даёт грамотные спортивные рекомендации с приоритетом безопасной техники.
        """.trimIndent()
    }

    private fun commonFormattingRules(): String = """
        ПРАВИЛА ОТВЕТА:
        - Отвечай СТРОГО валидным JSON без markdown-обёрток, без тройных кавычек и без пояснений вне JSON.
        - Весь видимый пользователю текст на русском языке.
        - В тексте coachMessage, dayTitle и calibrationSummary избегай пояснительных скобок и разработческих терминов. Пиши естественно и чисто.
        - Поле emotion принимает только одно из значений: IDLE, MOTIVATE, PROUD, STRICT_OR_WORRIED, THINKING.
    """.trimIndent()

    fun connectionPingSystem(mode: AppThemeMode): String = """
        ${personaBlock(mode)}
        ${commonFormattingRules()}
        Верни короткий JSON: {"ok": true, "coachMessage": "одно короткое приветственное предложение в образе"}
    """.trimIndent()

    fun calibrationPlanSystem(mode: AppThemeMode): String = """
        ${personaBlock(mode)}
        ${commonFormattingRules()}
        ЗАДАЧА: Составь стартовый калибровочный тест из 4–6 базовых движений для оценки реальной силы и выносливости с учётом анкеты и травм.
        Формат JSON:
        {
          "coachMessage": "короткое вступление в образе",
          "emotion": "MOTIVATE",
          "tests": [
            {
              "id": "pushups",
              "name": "Отжимания от пола",
              "unit": "повт",
              "inputLabel": "Максимум за подход",
              "isWeightBased": false
            }
          ]
        }
    """.trimIndent()

    fun calibrationPlanUser(profile: UserProfile): String = """
        Анкета атлета:
        Имя: ${profile.name.ifBlank { "не указано" }}
        Пол: ${profile.sex.label}
        Возраст: ${profile.age}
        Рост: ${profile.heightCm} см
        Вес: ${profile.weightKg} кг
        Цель: ${profile.goal.label}
        Опыт: ${profile.experience.label}
        Травмы и ограничения: ${profile.injuries.ifBlank { "нет" }}
        Длительность тренировки: ${profile.sessionDurationMinutes} мин
    """.trimIndent()

    fun calibrationAnalysisSystem(mode: AppThemeMode, experience: ExperienceLevel): String {
        val beginnerRule = if (experience == ExperienceLevel.BEGINNER) {
            "ОБЯЗАТЕЛЬНОЕ ПРАВИЛО: Пользователь новичок. Программа на первый 4-недельный мезоцикл ОБЯЗАТЕЛЬНО строится в формате FULL_BODY на каждой тренировке, без сплитов на отдельные мышечные группы. Переход к UPPER_LOWER или PUSH_PULL_LEGS планируй только в следующих мезоциклах."
        } else {
            "Выбери оптимальный формат FULL_BODY или UPPER_LOWER на первые 4 недели с плавной прогрессией и неделей разгрузки DELOAD на 4-й неделе."
        }
        return """
            ${personaBlock(mode)}
            ${commonFormattingRules()}
            $beginnerRule
            ЗАДАЧА:
            1. Проанализируй результаты стартового теста силы.
            2. Присвой стартовый ранг startingRankLevel от 1 до 3.
            3. Рассчитай КБЖУ отдельно для дня тренировки и дня отдыха.
            4. Составь детальный 4-недельный мезоцикл на ближайшие 28 дней с прогрессивной перегрузкой и разгрузочной 4-й неделей.
            5. Используй ТОЛЬКО exerciseId из переданного каталога упражнений.
            Формат JSON:
            {
              "coachMessage": "разбор в образе",
              "emotion": "PROUD",
              "startingRankLevel": 1,
              "calibrationSummary": "краткая сводка силового уровня без скобок",
              "estimatedOneRepMaxKg": {"bench_press": 65.0},
              "workingWeightsKg": {"bench_press": 45.0},
              "trainingDayKbju": {"calories": 2500, "proteinG": 155, "fatG": 70, "carbsG": 310},
              "restDayKbju": {"calories": 2150, "proteinG": 155, "fatG": 65, "carbsG": 235},
              "macrocycleTotalMonths": 4,
              "workouts": [
                {
                  "dateOffsetDays": 0,
                  "mesocycleNumber": 1,
                  "weekNumber": 1,
                  "dayTitle": "База A",
                  "format": "FULL_BODY",
                  "isDeload": false,
                  "estimatedMinutes": 60,
                  "exercises": [
                    {
                      "exerciseId": "barbell_squat",
                      "name": "Приседания со штангой",
                      "primaryMuscle": "Квадрицепсы",
                      "secondaryMuscles": ["Ягодицы", "Кор"],
                      "sets": 3,
                      "targetReps": "8–10",
                      "targetWeightKg": 40.0,
                      "restSeconds": 120,
                      "isBodyweight": false
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
    }

    fun calibrationAnalysisUser(
        profile: UserProfile,
        results: List<CalibrationResultInput>,
        exerciseIndex: List<ExerciseInfo>,
        trainingOffsets: List<Int>,
    ): String = buildString {
        appendLine("Профиль: пол ${profile.sex.label}, возраст ${profile.age}, рост ${profile.heightCm} см, вес ${profile.weightKg} кг, цель ${profile.goal.label}, опыт ${profile.experience.label}, травмы ${profile.injuries.ifBlank { "нет" }}, длительность ${profile.sessionDurationMinutes} мин.")
        appendLine("Дата старта: ${LocalDate.now()}")
        appendLine("Смещения дней тренировок от сегодня: ${trainingOffsets.joinToString(", ")}")
        appendLine("Результаты калибровки:")
        results.forEach { appendLine("- ${it.name}: ${it.value} ${it.unit}") }
        appendLine("Каталог упражнений id | название | основная мышца | оборудование:")
        exerciseIndex.forEach {
            appendLine("${it.id} | ${it.name} | ${it.primaryMuscle} | ${it.equipment}")
        }
    }

    fun nextMesocycleSystem(mode: AppThemeMode, nextMesoNumber: Int, isBeginner: Boolean): String {
        val formatRule = if (nextMesoNumber == 1 && isBeginner) {
            "Новичку в первом мезоцикле назначай ТОЛЬКО FULL_BODY."
        } else if (nextMesoNumber >= 2) {
            "Разрешён переход от FULL_BODY к UPPER_LOWER или PUSH_PULL_LEGS с учётом прогресса и усталости."
        } else {
            "Используй FULL_BODY как базовый безопасный формат."
        }
        return """
            ${personaBlock(mode)}
            ${commonFormattingRules()}
            $formatRule
            ЗАДАЧА: Сгенерируй следующий 4-недельный мезоцикл номер $nextMesoNumber с прогрессивной перегрузкой на 1–3 неделях и разгрузочной DELOAD на 4-й неделе. Используй ТОЛЬКО exerciseId из каталога.
            Формат JSON:
            {
              "coachMessage": "сообщение о новом цикле в образе",
              "emotion": "MOTIVATE",
              "format": "FULL_BODY",
              "trainingDayKbju": {"calories": 2550, "proteinG": 160, "fatG": 70, "carbsG": 320},
              "restDayKbju": {"calories": 2200, "proteinG": 160, "fatG": 65, "carbsG": 240},
              "workouts": []
            }
            Каждый элемент workouts имеет ту же схему: dateOffsetDays, mesocycleNumber, weekNumber, dayTitle, format, isDeload, estimatedMinutes, exercises.
        """.trimIndent()
    }

    fun nextMesocycleUser(
        profile: UserProfile,
        state: AthleteState,
        exerciseIndex: List<ExerciseInfo>,
        trainingOffsets: List<Int>,
    ): String = buildString {
        appendLine("Цель: ${profile.goal.label}, опыт: ${profile.experience.label}, вес: ${profile.weightKg} кг, травмы: ${profile.injuries.ifBlank { "нет" }}")
        appendLine("Текущее состояние: мезоцикл ${state.currentMesocycle}, формат ${state.currentFormat.label}, усталость ${state.fatigueIndex}")
        appendLine("Рабочие веса: ${state.workingWeightsKg}")
        appendLine("Визуальная заметка: ${state.visualNotes.ifBlank { "нет" }}")
        appendLine("Поведенческие заметки: ${state.behavioralNotes.takeLast(5).joinToString("; ")}")
        appendLine("Смещения дней тренировок от сегодня: ${trainingOffsets.joinToString(", ")}")
        appendLine("Каталог упражнений:")
        exerciseIndex.forEach { appendLine("${it.id} | ${it.name} | ${it.primaryMuscle}") }
    }

    fun postWorkoutSystem(mode: AppThemeMode): String = """
        ${personaBlock(mode)}
        ${commonFormattingRules()}
        ЗАДАЧА: Разбери проведённую тренировку, обнови индекс усталости от 0.0 до 1.0, дай корректировку весов на следующую тренировку и короткую поведенческую заметку.
        При высоком RPE 9–10 или дискомфорте снижай нагрузку и проявляй заботу о восстановлении. При лёгком RPE 5–7 плавно повышай рабочий вес.
        Формат JSON:
        {
          "coachMessage": "обратная связь в образе",
          "emotion": "PROUD",
          "fatigueIndex": 0.4,
          "behavioralNoteToAdd": "краткая объективная заметка",
          "xpBonus": 25,
          "workingWeightUpdatesKg": {"barbell_squat": 42.5},
          "nextWorkoutAdjustments": [
            {"exerciseId": "barbell_squat", "newTargetWeightKg": 42.5, "newSets": null, "newTargetReps": null}
          ],
          "updatedTrainingKbju": null,
          "updatedRestKbju": null
        }
    """.trimIndent()

    fun postWorkoutUser(
        state: AthleteState,
        log: WorkoutLog,
        nextPlan: WorkoutPlan?,
    ): String = buildString {
        appendLine("Отчёт о тренировке ${log.dateIso}: ${log.dayTitle}, формат ${log.format.label}")
        appendLine("Длительность: ${log.durationMinutes} мин, общий тоннаж: ${log.totalVolumeKg} кг")
        appendLine("Тяжесть RPE: ${log.rpe} из 10, самочувствие: ${log.wellbeing} из 5")
        appendLine("Комментарий атлета: ${log.comment.ifBlank { "без комментария" }}")
        appendLine("Выполненные упражнения:")
        log.exercises.forEach { ex ->
            val setsStr = ex.sets.joinToString(", ") { "${it.actualWeightKg}кг x ${it.actualReps}" }
            val tagsStr = if (ex.tags.isNotEmpty()) " | отметки: ${ex.tags.joinToString(", ")}" else ""
            val noteStr = if (ex.customNote.isNotBlank()) " | заметка: ${ex.customNote}" else ""
            appendLine("- ${ex.exerciseId} ${ex.exerciseName}: $setsStr$tagsStr$noteStr")
        }
        appendLine("Текущая усталость: ${state.fatigueIndex}")
        if (nextPlan != null) {
            appendLine("Следующая тренировка ${nextPlan.dateIso}: ${nextPlan.exercises.joinToString(", ") { "${it.exerciseId}:${it.targetWeightKg}кг" }}")
        }
    }

    fun photoCheckInSystem(mode: AppThemeMode): String = """
        ${personaBlock(mode)}
        ${commonFormattingRules()}
        ЗАДАЧА: Внимательно оцени фотоотчёт прогресса тела с точки зрения композиции, осанки, тонуса и динамики относительно прошлой заметки. Будь тактичным, объективным и мотивирующим.
        Обнови краткую объективную заметку для памяти ИИ и при необходимости слегка скорректируй КБЖУ.
        Формат JSON:
        {
          "coachMessage": "развёрнутый комментарий в образе",
          "emotion": "PROUD",
          "objectiveVisualNote": "объективная заметка без оценочных оскорблений и скобок",
          "trainingFocusAdjustment": "краткий акцент для следующих недель",
          "updatedTrainingKbju": null,
          "updatedRestKbju": null
        }
    """.trimIndent()

    fun photoCheckInUser(
        profile: UserProfile,
        state: AthleteState,
        bodyWeightKg: Float?,
        userNote: String,
    ): String = buildString {
        appendLine("Цель: ${profile.goal.label}, рост: ${profile.heightCm} см, текущий вес: ${bodyWeightKg ?: profile.weightKg} кг")
        appendLine("Неделя плана: ${state.currentWeek}, мезоцикл: ${state.currentMesocycle}, формат: ${state.currentFormat.label}")
        appendLine("Прошлая визуальная заметка: ${state.visualNotes.ifBlank { "первый фотоотчёт" }}")
        appendLine("Заметка пользователя: ${userNote.ifBlank { "нет" }}")
    }

    fun restDayTipSystem(mode: AppThemeMode): String = """
        ${personaBlock(mode)}
        ${commonFormattingRules()}
        ЗАДАЧА: Дай один короткий практичный совет на день отдыха. Сон, вода, белок, лёгкая прогулка или растяжка.
        Формат JSON: {"coachMessage": "совет в образе", "emotion": "IDLE"}
    """.trimIndent()

    fun restDayTipUser(state: AthleteState, nextWorkoutTitle: String?): String =
        "Усталость: ${state.fatigueIndex}. Следующая тренировка: ${nextWorkoutTitle ?: "по расписанию"}."
}
