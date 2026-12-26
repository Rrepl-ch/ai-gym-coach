package com.aigymcoach.app.core.util

import com.aigymcoach.app.domain.model.AppThemeMode
import com.aigymcoach.app.domain.model.CoachEmotion

object OfflineCoachLines {

    fun greetingForTrainingDay(mode: AppThemeMode): Pair<CoachEmotion, String> = when (mode) {
        AppThemeMode.BRUTAL_GYM -> CoachEmotion.MOTIVATE to
            "Ну что, салага, железо само себя не пожмёт. Разминайся чисто и держи спину ровно."
        AppThemeMode.ANIME_KAWAII -> CoachEmotion.MOTIVATE to
            "Братик, сегодня день тренировки! Я так в тебя верю, давай хорошо разомнёмся и бережно выполним каждый подход."
    }

    fun greetingForRestDay(mode: AppThemeMode): Pair<CoachEmotion, String> = when (mode) {
        AppThemeMode.BRUTAL_GYM -> CoachEmotion.IDLE to
            "Сегодня отдых, салага. Мышцы растут не в зале, а во сне и за столом. Добери белок и ляг вовремя."
        AppThemeMode.ANIME_KAWAII -> CoachEmotion.IDLE to
            "Братик, сегодня отдыхаем! Попей водички, поешь вкусный белок и сладко выспись, чтобы стать ещё сильнее."
    }

    fun setCompleted(mode: AppThemeMode, setNumber: Int): Pair<CoachEmotion, String> = when (mode) {
        AppThemeMode.BRUTAL_GYM -> CoachEmotion.PROUD to
            "Подход $setNumber закрыт, салага. Дыши ровно, таймер пошёл."
        AppThemeMode.ANIME_KAWAII -> CoachEmotion.PROUD to
            "Ура, братик! Подход $setNumber выполнен. Отдыхай и лови дыхание."
    }

    fun workoutCompleted(mode: AppThemeMode, rpe: Int): Pair<CoachEmotion, String> = when (mode) {
        AppThemeMode.BRUTAL_GYM -> if (rpe >= 9) {
            CoachEmotion.STRICT_OR_WORRIED to "Выложился на пределе, салага. Запиши всё и сегодня никаких лишних геройств, только еда и сон."
        } else {
            CoachEmotion.PROUD to "Хорошая работа, салага. Опыт в кармане, идём дальше по плану."
        }
        AppThemeMode.ANIME_KAWAII -> if (rpe >= 9) {
            CoachEmotion.STRICT_OR_WORRIED to "Братик, тебе было так тяжело... Я переживаю! Обязательно отдохни сегодня и хорошо поужинай."
        } else {
            CoachEmotion.PROUD to "Братик, ты огромный молодец! Я так горжусь тобой, тренировка закрыта!"
        }
    }

    fun photoSavedOffline(mode: AppThemeMode): Pair<CoachEmotion, String> = when (mode) {
        AppThemeMode.BRUTAL_GYM -> CoachEmotion.IDLE to
            "Снимок сохранил, салага. Подключи сеть или Vision-модель, и я разберу форму по делу."
        AppThemeMode.ANIME_KAWAII -> CoachEmotion.IDLE to
            "Братик, я бережно сохранила фото в альбом! Когда появится сеть или Vision-модель, я всё внимательно посмотрю."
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
