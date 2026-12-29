package com.aigymcoach.app.core.util

import com.aigymcoach.app.domain.model.AppThemeMode
import com.aigymcoach.app.domain.model.CoachEmotion

object OfflineCoachLines {

    private val brutalGymTrainingGreetings = listOf(
        "Ну что, салага, железо само себя не пожмёт. Разминайся чисто и держи спину ровно.",
        "Салага, сегодня железо ждёт. Разомни суставы, соберись и начинай подходы без суеты.",
        "Выходим на тренировку, салага. Техника выше эго, спина ровная, дыхание ровное.",
        "Салага, не время для оправданий. Разминка, рабочий вес, чистые повторы — вперёд."
    )

    private val animeKawaiiTrainingGreetings = listOf(
        "Братик, сегодня день тренировки! Я так в тебя верю, давай хорошо разомнёмся и бережно выполним каждый подход.",
        "Братик, привет! Тренируемся вместе, разомнемся и сделаем всё с удовольствием.",
        "Братик, готов к новым подходам? Я рядом, будем двигаться мягко и без спешки.",
        "Братик, сегодня отличный день для тренировки! Включи любимую музыку и начнём с разминки."
    )

    private val brutalGymRestDayGreetings = listOf(
        "Сегодня отдых, салага. Мышцы растут не в зале, а во сне и за столом. Добери белок и ляг вовремя.",
        "Салага, день отдыха — не повод расслабиться навсегда. Белок, вода и сон сделают своё дело.",
        "Отдыхаем, салага. Восстанавливайся активно: лёгкая прогулка, еда и ранний сон.",
        "Салага, мышцы благодарны за паузу. Добери белок и не бери завтра лишний вес."
    )

    private val animeKawaiiRestDayGreetings = listOf(
        "Братик, сегодня отдыхаем! Попей водички, поешь вкусный белок и сладко выспись, чтобы стать ещё сильнее.",
        "Братик, отдыхаем сегодня! Попей воды, поешь что-нибудь вкусное и хорошо выспись.",
        "Братик, сегодня можно просто отдохнуть и набраться сил. Лёгкая прогулка и хороший сон будут кстати.",
        "Братик, позаботься о себе: вода, белок и сладкий сон — всё, что нужно для следующей тренировки."
    )

    private val brutalGymExhaustedWorkouts = listOf(
        "Выложился на пределе, салага. Запиши всё и сегодня никаких лишних геройств, только еда и сон.",
        "Салага, предельная нагрузка — сигнал остановиться. Запиши подходы, поешь и восстанавливайся.",
        "Тяжело было, салага? Не геройствуй сегодня: еда, сон и спокойный день для восстановления.",
        "Салага, ты достиг предела. Зафиксируй результат и завтра возвращайся только после отдыха."
    )

    private val animeKawaiiExhaustedWorkouts = listOf(
        "Братик, тебе было так тяжело... Я переживаю! Обязательно отдохни сегодня и хорошо поужинай.",
        "Братик, тебе было очень тяжело... Давай сегодня просто отдохнём, поужинаем и хорошо выспимся.",
        "Братик, я вижу, как ты старался. Не нагружай себя сегодня, попей водички и отдохни.",
        "Братик, предел — это сигнал передохнуть. Запиши тренировку, поешь вкусно и наберись сил."
    )

    private val brutalGymCompletedWorkouts = listOf(
        "Хорошая работа, салага. Опыт в кармане, идём дальше по плану.",
        "Тренировка закрыта, салага. Чистая работа — такой результат и нужен, дальше по плану.",
        "Салага, подходы сделаны, программа выполняется. Запиши веса и готовься к следующей тренировке.",
        "Хороший день, салага. Не сбавляй темп: следующие подходы будут ещё лучше."
    )

    private val animeKawaiiCompletedWorkouts = listOf(
        "Братик, ты огромный молодец! Я так горжусь тобой, тренировка закрыта!",
        "Братик, тренировка завершена! Ты так красиво поработал, давай запишем результаты и немного отдохнём.",
        "Братик, ты молодец! Все подходы на месте, теперь попей водички и восстанавливайся.",
        "Братик, я горжусь тобой! Тренировка прошла отлично, завтра продолжим с новыми силами."
    )

    private val brutalGymPhotoSaved = listOf(
        "Снимок сохранил, салага. Подключи сеть или Vision-модель, и я разберу форму по делу.",
        "Фото в кармане, салага. Когда будет сеть, разберу технику и дам точные правки.",
        "Снимок сохранён, салага. Без сети форма пока подождёт, но фото не потерялось.",
        "Салага, фото сохранено. Подключайся к сети — разберу позу и скажу, что исправить."
    )

    private val animeKawaiiPhotoSaved = listOf(
        "Братик, я бережно сохранила фото в альбом! Когда появится сеть или Vision-модель, я всё внимательно посмотрю.",
        "Братик, фото бережно сохранилось! Когда появится сеть, я внимательно посмотрю на твою форму.",
        "Братик, я спрятала снимок в альбом. Скоро я всё рассмотрю и подскажу, как сделать лучше.",
        "Братик, фото в безопасности! Как только будет интернет, я внимательно изучу каждую позу."
    )

    fun greetingForTrainingDay(mode: AppThemeMode): Pair<CoachEmotion, String> = when (mode) {
        AppThemeMode.BRUTAL_GYM -> CoachEmotion.MOTIVATE to brutalGymTrainingGreetings.random()
        AppThemeMode.ANIME_KAWAII -> CoachEmotion.MOTIVATE to animeKawaiiTrainingGreetings.random()
    }

    fun greetingForRestDay(mode: AppThemeMode): Pair<CoachEmotion, String> = when (mode) {
        AppThemeMode.BRUTAL_GYM -> CoachEmotion.IDLE to brutalGymRestDayGreetings.random()
        AppThemeMode.ANIME_KAWAII -> CoachEmotion.IDLE to animeKawaiiRestDayGreetings.random()
    }

    fun setCompleted(mode: AppThemeMode, setNumber: Int): Pair<CoachEmotion, String> = when (mode) {
        AppThemeMode.BRUTAL_GYM -> CoachEmotion.PROUD to
            "Подход $setNumber закрыт, салага. Дыши ровно, таймер пошёл."
        AppThemeMode.ANIME_KAWAII -> CoachEmotion.PROUD to
            "Ура, братик! Подход $setNumber выполнен. Отдыхай и лови дыхание."
    }

    fun workoutCompleted(mode: AppThemeMode, rpe: Int): Pair<CoachEmotion, String> = when (mode) {
        AppThemeMode.BRUTAL_GYM -> if (rpe >= 9) {
            CoachEmotion.STRICT_OR_WORRIED to brutalGymExhaustedWorkouts.random()
        } else {
            CoachEmotion.PROUD to brutalGymCompletedWorkouts.random()
        }
        AppThemeMode.ANIME_KAWAII -> if (rpe >= 9) {
            CoachEmotion.STRICT_OR_WORRIED to animeKawaiiExhaustedWorkouts.random()
        } else {
            CoachEmotion.PROUD to animeKawaiiCompletedWorkouts.random()
        }
    }

    fun photoSavedOffline(mode: AppThemeMode): Pair<CoachEmotion, String> = when (mode) {
        AppThemeMode.BRUTAL_GYM -> CoachEmotion.IDLE to brutalGymPhotoSaved.random()
        AppThemeMode.ANIME_KAWAII -> CoachEmotion.IDLE to animeKawaiiPhotoSaved.random()
    }

    fun thinking(mode: AppThemeMode): Pair<CoachEmotion, String> = when (mode) {
        AppThemeMode.BRUTAL_GYM -> CoachEmotion.THINKING to
            "Секунду, салага, прикидываю веса и нагрузку."
        AppThemeMode.ANIME_KAWAII -> CoachEmotion.THINKING to
            "Братик, подожди минутку, я аккуратно всё считаю..."
    }

    fun themeSwitched(mode: AppThemeMode): Pair<CoachEmotion, String> = when (mode) {
        AppThemeMode.BRUTAL_GYM -> CoachEmotion.MOTIVATE to
            "Василис в строю, салага. Меньше шума, больше дела."
        AppThemeMode.ANIME_KAWAII -> CoachEmotion.PROUD to
            "Приветик, братик! Это Юки, теперь я буду рядом и помогу тебе на каждой тренировке!"
    }
}
